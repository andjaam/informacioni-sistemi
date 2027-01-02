package rs.matf.rentacar.servis;

import static rs.matf.rentacar.servis.PoslovnaGreska.proveri;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import rs.matf.rentacar.model.*;
import rs.matf.rentacar.repozitorijum.*;
import rs.matf.rentacar.servis.Prikazi.NajamPrikaz;

/** Slučaj upotrebe "Vraćanje vozila", koraci 4-14. */
@Service
@Transactional
public class VracanjeServis {
    public record NovoOstecenje(String opis, BigDecimal procena) {
    }

    private final NajamServis najmovi;
    private final PregledRepozitorijum pregledi;
    private final ObracunRepozitorijum obracuni;
    private final UplataRepozitorijum uplate;
    private final NalogRepozitorijum nalozi;
    private final ZaposleniRepozitorijum radnici;
    private final TrenutniZaposleni zaposleni;
    private final Tarifa tarifa;
    private final Clock sat;

    VracanjeServis(NajamServis najmovi, PregledRepozitorijum pregledi, ObracunRepozitorijum obracuni,
                   UplataRepozitorijum uplate, NalogRepozitorijum nalozi, ZaposleniRepozitorijum radnici,
                   TrenutniZaposleni zaposleni, Tarifa tarifa, Clock sat) {
        this.najmovi = najmovi;
        this.pregledi = pregledi;
        this.obracuni = obracuni;
        this.uplate = uplate;
        this.nalozi = nalozi;
        this.radnici = radnici;
        this.zaposleni = zaposleni;
        this.tarifa = tarifa;
        this.sat = sat;
    }

    /** Koraci 4-8: zapisnik o vraćanju i obračun. Može da se ponovi dok troškovi nisu rešeni. */
    public NajamPrikaz sacuvajZapisnik(Long id, LocalDateTime vreme, int kilometraza, int nivoGoriva,
                                       boolean opremaKompletna, String napomena, List<NovoOstecenje> nova,
                                       Long mehanicarId) {
        Iznajmljivanje i = uToku(id);
        PregledVozila preuzimanje = najmovi.pregled(i, TipPregleda.PREUZIMANJE);
        proveri(!vreme.isBefore(i.getStvarniPocetak().minusMinutes(1)), "Vreme vraćanja je pre početka najma.");
        proveri(!vreme.isAfter(LocalDateTime.now(sat).plusMinutes(1)), "Vreme vraćanja je u budućnosti.");
        proveri(kilometraza >= preuzimanje.getKilometraza(),
                "Kilometraža je manja nego pri preuzimanju (" + preuzimanje.getKilometraza() + " km).");

        Obracun o = obracuni.findByIznajmljivanje(i).orElseGet(Obracun::new);
        proveri(o.getIshod() == Obracun.Ishod.NEIZMIREN || o.getIshod() == Obracun.Ishod.BEZ_TROSKOVA,
                "Troškovi su već rešeni, zapisnik ne može da se menja.");
        PregledVozila p = pregledi.findByIznajmljivanjeAndTip(i, TipPregleda.VRACANJE).orElseGet(PregledVozila::new);
        proveri(!p.isPotpisan(), "Zapisnik je već potpisan i ne može da se menja.");
        p.setIznajmljivanje(i);
        p.setZaposleni(zaposleni.vrati());
        p.setTip(TipPregleda.VRACANJE);
        p.setDatumVreme(vreme);
        p.setKilometraza(kilometraza);
        p.setNivoGoriva(nivoGoriva);
        p.setOpremaKompletna(opremaKompletna);
        p.setNapomena(napomena);
        p.getOstecenja().clear();
        for (NovoOstecenje n : nova) {
            Ostecenje ost = new Ostecenje();
            ost.setOpis(n.opis());
            ost.setIznosStete(Tarifa.iznos(n.procena()));
            p.dodajOstecenje(ost);
        }
        pregledi.saveAndFlush(p);

        obracunaj(o, i, preuzimanje, p);
        uskladiNalog(i, p, mehanicarId);
        return najmovi.prikazi(i);
    }

    /** Koraci 10-11. */
    public NajamPrikaz evidentirajUplatu(Long id, NacinPlacanja nacin) {
        Iznajmljivanje i = uToku(id);
        Obracun o = neizmiren(i);
        Uplata u = new Uplata();
        u.setIznajmljivanje(i);
        u.setZaposleni(zaposleni.vrati());
        u.setIznos(o.getUkupno());
        u.setNacin(nacin);
        u.setSvrha(SvrhaUplate.DODATNI_TROSKOVI);
        u.setVreme(LocalDateTime.now(sat));
        uplate.save(u);
        o.setIshod(Obracun.Ishod.NAPLACEN);
        return najmovi.prikazi(i);
    }

    /** A4: kupac ne plaća, iznos se beleži kao dug i blokira nove rezervacije. */
    public NajamPrikaz evidentirajDug(Long id, String napomena) {
        Iznajmljivanje i = uToku(id);
        Obracun o = neizmiren(i);
        o.setIshod(Obracun.Ishod.DUG);
        o.setNapomena(napomena);
        i.getKupac().setDug(i.getKupac().getDug().add(o.getUkupno()));
        return najmovi.prikazi(i);
    }

    /** Korak 12. */
    public NajamPrikaz potpisiZapisnik(Long id) {
        Iznajmljivanje i = uToku(id);
        PregledVozila p = najmovi.pregled(i, TipPregleda.VRACANJE);
        proveri(najmovi.obracun(i).getIshod() != Obracun.Ishod.NEIZMIREN, "Prvo naplatite troškove ili evidentirajte dug.");
        p.setPotpisan(true);
        return najmovi.prikazi(i);
    }

    /** Koraci 13-14. Najam se ne zatvara bez potpisanog zapisnika. */
    public NajamPrikaz zatvori(Long id) {
        Iznajmljivanje i = uToku(id);
        PregledVozila p = najmovi.pregled(i, TipPregleda.VRACANJE);
        proveri(p.isPotpisan(), "Zapisnik o vraćanju još nije potpisan.");
        i.setStatus(StatusIznajmljivanja.ZAVRSEN);
        i.setStvarnoVracanje(p.getDatumVreme());
        Vozilo v = i.getVozilo();
        v.setKilometraza(p.getKilometraza());
        if (v.getStatus() != StatusVozila.NEISPRAVNO) {
            v.setStatus(StatusVozila.DOSTUPNO);
        }
        return najmovi.prikazi(i);
    }

    private void obracunaj(Obracun o, Iznajmljivanje i, PregledVozila preuzimanje, PregledVozila vracanje) {
        Ugovor ugovor = najmovi.ugovor(i);
        long minuta = Math.max(0, Duration.between(i.getKraj(), vracanje.getDatumVreme()).toMinutes());
        int predjeno = vracanje.getKilometraza() - preuzimanje.getKilometraza();
        int prekoraceno = Math.max(0, predjeno - ugovor.getDozvoljenaKilometraza());
        o.setIznajmljivanje(i);
        o.setMinutaKasnjenja(minuta);
        o.setPenal(tarifa.penal(minuta, i.getCenaPoDanu()));
        o.setGorivo(tarifa.gorivo(preuzimanje.getNivoGoriva(), vracanje.getNivoGoriva()));
        o.setPrekoraceniKilometri(prekoraceno);
        o.setKilometraza(Tarifa.iznos(ugovor.getCenaPoKilometru().multiply(BigDecimal.valueOf(prekoraceno))));
        o.setSteta(vracanje.getOstecenja().stream().map(Ostecenje::getIznosStete)
                .reduce(Tarifa.iznos(BigDecimal.ZERO), BigDecimal::add));
        o.setUkupno(o.getPenal().add(o.getGorivo()).add(o.getKilometraza()).add(o.getSteta()));
        o.setIshod(o.getUkupno().signum() == 0 ? Obracun.Ishod.BEZ_TROSKOVA : Obracun.Ishod.NEIZMIREN);
        obracuni.save(o);
    }

    /** A2.3: novo oštećenje otvara nalog za popravku, a vozilo postaje NEISPRAVNO. */
    private void uskladiNalog(Iznajmljivanje i, PregledVozila p, Long mehanicarId) {
        var postojeci = nalozi.findByIznajmljivanje(i);
        if (p.getOstecenja().isEmpty()) {
            postojeci.ifPresent(nalozi::delete);
            i.getVozilo().setStatus(StatusVozila.IZNAJMLJENO);
            return;
        }
        proveri(mehanicarId != null, "Izaberite mehaničara koji je procenio oštećenje.");
        Zaposleni mehanicar = radnici.findById(mehanicarId).filter(z -> z.getUloga() == Uloga.MEHANICAR)
                .orElseThrow(() -> new PoslovnaGreska("Oštećenje mora da proceni mehaničar."));
        NalogZaPopravku n = postojeci.orElseGet(NalogZaPopravku::new);
        n.setVozilo(i.getVozilo());
        n.setIznajmljivanje(i);
        n.setMehanicar(mehanicar);
        n.setOtvoren(LocalDateTime.now(sat));
        n.setOpis(p.getOstecenja().stream().map(Ostecenje::getOpis).collect(Collectors.joining("; ")));
        n.setProcenaTroska(p.getOstecenja().stream().map(Ostecenje::getIznosStete).reduce(BigDecimal.ZERO, BigDecimal::add));
        nalozi.save(n);
        i.getVozilo().setStatus(StatusVozila.NEISPRAVNO);
    }

    private Iznajmljivanje uToku(Long id) {
        Iznajmljivanje i = najmovi.nadji(id);
        proveri(i.getStatus() == StatusIznajmljivanja.AKTIVAN || i.getStatus() == StatusIznajmljivanja.KASNI,
                "Najam nije u toku (status " + i.getStatus() + ").");
        return i;
    }

    private Obracun neizmiren(Iznajmljivanje i) {
        Obracun o = najmovi.obracun(i);
        proveri(o.getIshod() == Obracun.Ishod.NEIZMIREN, "Nema neizmirenih troškova.");
        return o;
    }
}
