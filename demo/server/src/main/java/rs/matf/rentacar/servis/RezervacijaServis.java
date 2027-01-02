package rs.matf.rentacar.servis;

import static rs.matf.rentacar.servis.PoslovnaGreska.proveri;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import rs.matf.rentacar.model.*;
import rs.matf.rentacar.repozitorijum.*;
import rs.matf.rentacar.servis.Prikazi.*;

/** Pronalaženje kupca i rezervacije i rezervacija na šalteru (preuzimanje vozila, koraci 2-4, S1, S2, A1-A3). */
@Service
@Transactional
public class RezervacijaServis {
    public record NoviKupac(String ime, String prezime, LocalDate datumRodjenja, String telefon, String email,
                            String brojVozackeDozvole) {
    }

    private final KupacRepozitorijum kupci;
    private final VoziloRepozitorijum vozila;
    private final IznajmljivanjeRepozitorijum iznajmljivanja;
    private final UplataRepozitorijum uplate;
    private final NajamServis najmovi;
    private final TrenutniZaposleni zaposleni;
    private final Clock sat;

    RezervacijaServis(KupacRepozitorijum kupci, VoziloRepozitorijum vozila, IznajmljivanjeRepozitorijum iznajmljivanja,
                      UplataRepozitorijum uplate, NajamServis najmovi, TrenutniZaposleni zaposleni, Clock sat) {
        this.kupci = kupci;
        this.vozila = vozila;
        this.iznajmljivanja = iznajmljivanja;
        this.uplate = uplate;
        this.najmovi = najmovi;
        this.zaposleni = zaposleni;
        this.sat = sat;
    }

    /** Korak 3: kupac i njegove rezervacije za današnji dan. */
    @Transactional(readOnly = true)
    public PretragaKupca pronadji(String brojVozacke) {
        LocalDateTime danas = LocalDate.now(sat).atStartOfDay();
        return kupci.findByBrojVozackeDozvole(brojVozacke.trim())
                .map(k -> new PretragaKupca(KupacPrikaz.od(k),
                        iznajmljivanja.findByKupacAndStatusAndPocetakBetweenOrderByPocetak(
                                        k, StatusIznajmljivanja.REZERVISANO, danas, danas.plusDays(1).minusNanos(1))
                                .stream().map(najmovi::prikazi).toList()))
                .orElse(new PretragaKupca(null, List.of()));
    }

    /** S2.2 i S2.3: vozila slobodna u periodu, sa cenama. */
    @Transactional(readOnly = true)
    public List<PonudaPrikaz> ponuda(LocalDateTime pocetak, LocalDateTime kraj, String kategorija, String marka,
                                     BigDecimal maksimalnaCena) {
        proveriPeriod(pocetak, kraj);
        long dana = Tarifa.brojDana(pocetak, kraj);
        return vozila.slobodna(pocetak, kraj).stream()
                .filter(v -> spremnoZaDan(v, pocetak))
                .filter(v -> prazno(kategorija) || v.getKategorija().getNaziv().equals(kategorija))
                .filter(v -> prazno(marka) || v.getMarka().toLowerCase().contains(marka.trim().toLowerCase()))
                .filter(v -> maksimalnaCena == null || v.getCenaPoDanu().compareTo(maksimalnaCena) <= 0)
                .map(v -> new PonudaPrikaz(VoziloPrikaz.od(v), dana, ukupno(v.getCenaPoDanu(), dana)))
                .toList();
    }

    /** S2.5 i S2.6: kreira kupca ako je nov i rezervaciju sa statusom REZERVISANO. */
    public NajamPrikaz rezervisi(Long kupacId, NoviKupac novi, Long voziloId, LocalDateTime pocetak,
                                 LocalDateTime kraj) {
        proveriPeriod(pocetak, kraj);
        Kupac kupac = kupacId != null
                ? kupci.findById(kupacId).orElseThrow(() -> new PoslovnaGreska("Kupac ne postoji."))
                : kreiraj(novi);
        proveri(kupac.getStatusNaloga() == StatusNaloga.AKTIVAN, "Nalog kupca je deaktiviran.");
        proveri(kupac.getDug().signum() == 0,
                "Kupac ima neizmiren dug od " + kupac.getDug() + " €. Nova rezervacija nije moguća dok se dug ne izmiri.");

        // Zaključavanje pa provera: dva šaltera ne mogu da rezervišu isto vozilo za isti period.
        Vozilo vozilo = vozila.nadjiZaIzmenu(voziloId).orElseThrow(() -> new PoslovnaGreska("Vozilo ne postoji."));
        proveri(vozila.slobodna(pocetak, kraj).contains(vozilo) && spremnoZaDan(vozilo, pocetak),
                "Vozilo više nije dostupno u izabranom periodu.");

        Iznajmljivanje i = new Iznajmljivanje();
        i.setKupac(kupac);
        i.setVozilo(vozilo);
        i.setKreiraoZaposleni(zaposleni.vrati());
        i.setDatumKreiranja(LocalDateTime.now(sat));
        i.setPocetak(pocetak);
        i.setKraj(kraj);
        i.setCenaPoDanu(vozilo.getCenaPoDanu());
        i.setUkupnaCena(ukupno(vozilo.getCenaPoDanu(), Tarifa.brojDana(pocetak, kraj)));
        return najmovi.prikazi(iznajmljivanja.save(i));
    }

    /** A1, A3 i A4: otkazivanje sa razlogom. Posle uplate nije moguće, jer povraćaj novca nije predviđen. */
    public NajamPrikaz otkazi(Long id, String razlog) {
        Iznajmljivanje i = rezervisano(id);
        proveri(uplate.findByIznajmljivanjeAndSvrha(i, SvrhaUplate.NAJAM).isEmpty(),
                "Najam je već plaćen, pa rezervacija ne može da se otkaže.");
        i.setStatus(StatusIznajmljivanja.OTKAZANO);
        i.setRazlogOtkazivanja(razlog);
        i.setDatumOtkazivanja(LocalDateTime.now(sat));
        return najmovi.prikazi(i);
    }

    /** A3.2: zamenska vozila iste ili više kategorije. */
    @Transactional(readOnly = true)
    public List<VoziloPrikaz> zamenska(Long id) {
        Iznajmljivanje i = rezervisano(id);
        return vozila.slobodna(i.getPocetak(), i.getKraj()).stream()
                .filter(v -> v.getStatus() == StatusVozila.DOSTUPNO)
                .filter(v -> v.getKategorija().getRang() >= i.getVozilo().getKategorija().getRang())
                .map(VoziloPrikaz::od).toList();
    }

    /** A3.3: upisuje zamensko vozilo. Cena ostaje ista. */
    public NajamPrikaz zameni(Long id, Long voziloId) {
        Iznajmljivanje i = rezervisano(id);
        proveri(i.getVozilo().getStatus() != StatusVozila.DOSTUPNO, "Rezervisano vozilo je spremno, zamena nije potrebna.");
        Vozilo novo = vozila.nadjiZaIzmenu(voziloId).orElseThrow(() -> new PoslovnaGreska("Vozilo ne postoji."));
        proveri(zamenska(id).stream().anyMatch(v -> v.id().equals(voziloId)), "Izabrano vozilo ne može biti zamena.");
        i.setVozilo(novo);
        return najmovi.prikazi(i);
    }

    Iznajmljivanje rezervisano(Long id) {
        Iznajmljivanje i = najmovi.nadji(id);
        proveri(i.getStatus() == StatusIznajmljivanja.REZERVISANO,
                "Ova radnja je moguća samo za rezervaciju (trenutni status je " + i.getStatus() + ").");
        return i;
    }

    private Kupac kreiraj(NoviKupac n) {
        proveri(n != null && !prazno(n.ime()) && !prazno(n.prezime()) && !prazno(n.email())
                && !prazno(n.brojVozackeDozvole()) && !prazno(n.telefon()) && n.datumRodjenja() != null,
                "Unesite sve podatke o novom kupcu.");
        proveri(!n.datumRodjenja().isAfter(LocalDate.now(sat).minusYears(18)), "Kupac mora biti punoletan.");
        proveri(kupci.findByBrojVozackeDozvole(n.brojVozackeDozvole().trim()).isEmpty(),
                "Kupac sa ovim brojem vozačke dozvole već postoji.");
        proveri(!kupci.existsByEmailIgnoreCase(n.email().trim()), "Kupac sa ovom mejl adresom već postoji.");
        Kupac k = new Kupac();
        k.setIme(n.ime().trim());
        k.setPrezime(n.prezime().trim());
        k.setDatumRodjenja(n.datumRodjenja());
        k.setTelefon(n.telefon().trim());
        k.setEmail(n.email().trim());
        k.setBrojVozackeDozvole(n.brojVozackeDozvole().trim());
        return kupci.save(k);
    }

    private void proveriPeriod(LocalDateTime pocetak, LocalDateTime kraj) {
        proveri(pocetak != null && kraj != null && kraj.isAfter(pocetak), "Vraćanje mora biti posle preuzimanja.");
        proveri(!pocetak.isBefore(LocalDateTime.now(sat).minusHours(1)), "Početak najma je u prošlosti.");
    }

    /** Ako najam počinje danas, vozilo mora već da bude u poslovnici. */
    private boolean spremnoZaDan(Vozilo v, LocalDateTime pocetak) {
        return v.getStatus() == StatusVozila.DOSTUPNO || pocetak.toLocalDate().isAfter(LocalDate.now(sat));
    }

    private static BigDecimal ukupno(BigDecimal cena, long dana) {
        return Tarifa.iznos(cena.multiply(BigDecimal.valueOf(dana)));
    }

    private static boolean prazno(String s) {
        return s == null || s.isBlank();
    }
}
