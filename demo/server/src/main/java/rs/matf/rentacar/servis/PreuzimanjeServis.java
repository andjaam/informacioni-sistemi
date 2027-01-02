package rs.matf.rentacar.servis;

import static rs.matf.rentacar.servis.PoslovnaGreska.proveri;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import rs.matf.rentacar.model.*;
import rs.matf.rentacar.repozitorijum.*;
import rs.matf.rentacar.servis.Prikazi.NajamPrikaz;

/**
 * Slučaj upotrebe "Preuzimanje vozila", koraci 6-21.
 * Redosled koraka proverava server, pa se ne može zaobići iz pregledača.
 */
@Service
@Transactional
public class PreuzimanjeServis {
    private final NajamServis najmovi;
    private final RezervacijaServis rezervacije;
    private final UgovorRepozitorijum ugovori;
    private final UplataRepozitorijum uplate;
    private final PregledRepozitorijum pregledi;
    private final TrenutniZaposleni zaposleni;
    private final Tarifa tarifa;
    private final Clock sat;

    PreuzimanjeServis(NajamServis najmovi, RezervacijaServis rezervacije, UgovorRepozitorijum ugovori,
                      UplataRepozitorijum uplate, PregledRepozitorijum pregledi, TrenutniZaposleni zaposleni,
                      Tarifa tarifa, Clock sat) {
        this.najmovi = najmovi;
        this.rezervacije = rezervacije;
        this.ugovori = ugovori;
        this.uplate = uplate;
        this.pregledi = pregledi;
        this.zaposleni = zaposleni;
        this.tarifa = tarifa;
        this.sat = sat;
    }

    /** Koraci 6-8: provera dokumenata, zatim generisanje ugovora. */
    public NajamPrikaz potvrdiDokumenta(Long id, LocalDate vozackaVaziDo, boolean dokumentaIspravna) {
        Iznajmljivanje i = rezervacije.rezervisano(id);
        proveri(i.getVozilo().getStatus() == StatusVozila.DOSTUPNO, "Rezervisano vozilo nije spremno. Izaberite zamensko vozilo.");
        proveri(dokumentaIspravna, "Potvrdite da ste proverili ličnu kartu i vozačku dozvolu.");
        proveri(ugovori.findByIznajmljivanje(i).isEmpty(), "Ugovor je već napravljen.");
        proveri(!vozackaVaziDo.isBefore(i.getKraj().toLocalDate()),
                "Vozačka dozvola ne važi do kraja najma. Vratite dokumenta kupcu i otkažite rezervaciju.");
        i.getKupac().setVozackaVaziDo(vozackaVaziDo);

        Ugovor u = new Ugovor();
        u.setIznajmljivanje(i);
        u.setDatum(LocalDateTime.now(sat));
        u.setDozvoljenaKilometraza((int) Tarifa.brojDana(i.getPocetak(), i.getKraj()) * tarifa.kilometaraPoDanu());
        u.setCenaPoKilometru(tarifa.cenaPoKilometru());
        ugovori.save(u);
        u.setBroj("%d-%04d".formatted(u.getDatum().getYear(), u.getId()));
        return najmovi.prikazi(i);
    }

    /** Koraci 10-12: uplata najma. */
    public NajamPrikaz evidentirajUplatu(Long id, NacinPlacanja nacin) {
        Iznajmljivanje i = rezervacije.rezervisano(id);
        najmovi.ugovor(i);
        proveri(uplate.findByIznajmljivanjeAndSvrha(i, SvrhaUplate.NAJAM).isEmpty(), "Najam je već plaćen.");
        Uplata u = new Uplata();
        u.setIznajmljivanje(i);
        u.setZaposleni(zaposleni.vrati());
        u.setIznos(i.getUkupnaCena());
        u.setNacin(nacin);
        u.setSvrha(SvrhaUplate.NAJAM);
        u.setVreme(LocalDateTime.now(sat));
        uplate.save(u);
        return najmovi.prikazi(i);
    }

    /** Koraci 14-15: kupac i zaposleni su potpisali odštampan ugovor. */
    public NajamPrikaz potpisiUgovor(Long id) {
        Iznajmljivanje i = rezervacije.rezervisano(id);
        Ugovor u = najmovi.ugovor(i);
        najmovi.uplata(i, SvrhaUplate.NAJAM);
        u.setPotpisan(true);
        return najmovi.prikazi(i);
    }

    /** Koraci 16-18. Dok zapisnik nije potpisan, može da se dopuni (A5). */
    public NajamPrikaz sacuvajZapisnik(Long id, int kilometraza, int nivoGoriva, boolean opremaKompletna,
                                       String napomena, List<String> ostecenja) {
        Iznajmljivanje i = rezervacije.rezervisano(id);
        proveri(najmovi.ugovor(i).isPotpisan(), "Ugovor još nije potpisan.");
        proveri(kilometraza >= i.getVozilo().getKilometraza(),
                "Kilometraža ne može biti manja od poslednje evidentirane (" + i.getVozilo().getKilometraza() + " km).");
        PregledVozila p = pregledi.findByIznajmljivanjeAndTip(i, TipPregleda.PREUZIMANJE).orElseGet(PregledVozila::new);
        proveri(!p.isPotpisan(), "Zapisnik je već potpisan i ne može da se menja.");
        p.setIznajmljivanje(i);
        p.setZaposleni(zaposleni.vrati());
        p.setTip(TipPregleda.PREUZIMANJE);
        p.setDatumVreme(LocalDateTime.now(sat));
        p.setKilometraza(kilometraza);
        p.setNivoGoriva(nivoGoriva);
        p.setOpremaKompletna(opremaKompletna);
        p.setNapomena(napomena);
        p.getOstecenja().clear();
        for (String opis : ostecenja) {
            Ostecenje o = new Ostecenje();
            o.setOpis(opis);
            p.dodajOstecenje(o);
        }
        pregledi.saveAndFlush(p);
        return najmovi.prikazi(i);
    }

    /** Korak 19. */
    public NajamPrikaz potpisiZapisnik(Long id) {
        Iznajmljivanje i = rezervacije.rezervisano(id);
        najmovi.pregled(i, TipPregleda.PREUZIMANJE).setPotpisan(true);
        return najmovi.prikazi(i);
    }

    /** Koraci 20-21. Vozilo se ne izdaje bez uplate, potpisanog ugovora i potpisanog zapisnika. */
    public NajamPrikaz potvrdiPrimopredaju(Long id) {
        Iznajmljivanje i = rezervacije.rezervisano(id);
        proveri(najmovi.ugovor(i).isPotpisan(), "Ugovor još nije potpisan.");
        najmovi.uplata(i, SvrhaUplate.NAJAM);
        PregledVozila p = najmovi.pregled(i, TipPregleda.PREUZIMANJE);
        proveri(p.isPotpisan(), "Zapisnik o stanju vozila još nije potpisan.");
        proveri(i.getVozilo().getStatus() == StatusVozila.DOSTUPNO, "Vozilo trenutno nije dostupno.");
        i.setStatus(StatusIznajmljivanja.AKTIVAN);
        i.setStvarniPocetak(LocalDateTime.now(sat));
        i.getVozilo().setStatus(StatusVozila.IZNAJMLJENO);
        i.getVozilo().setKilometraza(p.getKilometraza());
        return najmovi.prikazi(i);
    }
}
