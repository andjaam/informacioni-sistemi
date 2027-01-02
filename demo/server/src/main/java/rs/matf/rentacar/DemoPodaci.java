package rs.matf.rentacar;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import rs.matf.rentacar.model.*;
import rs.matf.rentacar.repozitorijum.*;
import rs.matf.rentacar.servis.PlanerZadataka;
import rs.matf.rentacar.servis.Tarifa;

/** Izmišljeni podaci za demo. Vremena su u odnosu na trenutak pokretanja, pa demo radi svakog dana. */
@Component
public class DemoPodaci implements CommandLineRunner {
    private final ZaposleniRepozitorijum zaposleni;
    private final KupacRepozitorijum kupci;
    private final KategorijaRepozitorijum kategorije;
    private final VoziloRepozitorijum vozila;
    private final IznajmljivanjeRepozitorijum iznajmljivanja;
    private final UgovorRepozitorijum ugovori;
    private final UplataRepozitorijum uplate;
    private final PregledRepozitorijum pregledi;
    private final PasswordEncoder lozinke;
    private final PlanerZadataka planer;
    private final Tarifa tarifa;
    private final Clock sat;
    private final String lozinka;

    DemoPodaci(ZaposleniRepozitorijum zaposleni, KupacRepozitorijum kupci, KategorijaRepozitorijum kategorije,
               VoziloRepozitorijum vozila, IznajmljivanjeRepozitorijum iznajmljivanja, UgovorRepozitorijum ugovori,
               UplataRepozitorijum uplate, PregledRepozitorijum pregledi, PasswordEncoder lozinke, PlanerZadataka planer,
               Tarifa tarifa, Clock sat, @Value("${demo.lozinka}") String lozinka) {
        this.zaposleni = zaposleni;
        this.kupci = kupci;
        this.kategorije = kategorije;
        this.vozila = vozila;
        this.iznajmljivanja = iznajmljivanja;
        this.ugovori = ugovori;
        this.uplate = uplate;
        this.pregledi = pregledi;
        this.lozinke = lozinke;
        this.planer = planer;
        this.tarifa = tarifa;
        this.sat = sat;
        this.lozinka = lozinka;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (zaposleni.count() > 0) {
            return;
        }
        LocalDateTime sada = LocalDateTime.now(sat).truncatedTo(ChronoUnit.MINUTES);
        Zaposleni ana = radnik("Ana", "Anić", "ana@primer.rs", Uloga.ZAPOSLENI);
        radnik("Marko", "Marić", "marko@primer.rs", Uloga.MEHANICAR);

        KategorijaVozila ekonomska = kategorija("Ekonomska", 1);
        KategorijaVozila kompaktna = kategorija("Kompaktna", 2);
        KategorijaVozila suv = kategorija("SUV", 3);
        KategorijaVozila limuzina = kategorija("Limuzina", 4);

        Vozilo golf = vozilo("BG 001-AA", "Volkswagen", "Golf", 2023, kompaktna, "45", 42150, StatusVozila.DOSTUPNO);
        Vozilo fabia = vozilo("BG 002-AB", "Škoda", "Fabia", 2022, ekonomska, "35", 58300, StatusVozila.IZNAJMLJENO);
        Vozilo duster = vozilo("BG 003-AC", "Dacia", "Duster", 2024, suv, "55", 21900, StatusVozila.NEISPRAVNO);
        Vozilo corolla = vozilo("BG 005-AE", "Toyota", "Corolla", 2023, kompaktna, "45", 33700, StatusVozila.IZNAJMLJENO);
        vozilo("BG 004-AD", "Opel", "Corsa", 2021, ekonomska, "33", 71200, StatusVozila.DOSTUPNO);
        vozilo("BG 006-AF", "Hyundai", "Tucson", 2024, suv, "62", 15400, StatusVozila.DOSTUPNO);
        vozilo("BG 007-AG", "Škoda", "Superb", 2024, limuzina, "70", 18800, StatusVozila.DOSTUPNO);
        vozilo("BG 008-AH", "Fiat", "Punto", 2012, ekonomska, "25", 198000, StatusVozila.DEAKTIVIRANO);

        // 1. Kupac sa online rezervacijom za danas: osnovni tok preuzimanja
        rezervacija(kupac("Petar", "Petrović", "petar@primer.rs", "100000001", "0"), golf, sada, 3, null);
        // 2. Rezervisano vozilo je u kvaru: zamensko vozilo (A3)
        rezervacija(kupac("Jovana", "Jović", "jovana@primer.rs", "100000002", "0"), duster, sada, 2, null);
        // 3. Registrovan kupac bez rezervacije: rezervacija na šalteru (S2)
        kupac("Nikola", "Nikolić", "nikola@primer.rs", "100000003", "0");
        // 4. Kupac sa dugom: nova rezervacija je blokirana
        kupac("Ivan", "Ivić", "ivan@primer.rs", "100000004", "40");
        // 5. Najam koji kasni dva i po sata: vraćanje sa penalom (A1)
        najam(kupac("Milica", "Milić", "milica@primer.rs", "100000005", "0"), corolla, ana,
                sada.minusDays(3).minusMinutes(150), 3);
        // 6. Najam koji je u roku: vraćanje bez troškova (A3)
        najam(kupac("Stefan", "Stević", "stefan@primer.rs", "100000006", "0"), fabia, ana, sada.minusDays(1), 2);

        planer.proveri();
    }

    private Zaposleni radnik(String ime, String prezime, String email, Uloga uloga) {
        Zaposleni z = new Zaposleni();
        z.setIme(ime);
        z.setPrezime(prezime);
        z.setEmail(email);
        z.setLozinkaHash(lozinke.encode(lozinka));
        z.setUloga(uloga);
        return zaposleni.save(z);
    }

    private KategorijaVozila kategorija(String naziv, int rang) {
        KategorijaVozila k = new KategorijaVozila();
        k.setNaziv(naziv);
        k.setRang(rang);
        return kategorije.save(k);
    }

    private Vozilo vozilo(String oznaka, String marka, String model, int godiste, KategorijaVozila kategorija,
                          String cena, int km, StatusVozila status) {
        Vozilo v = new Vozilo();
        v.setRegistarskaOznaka(oznaka);
        v.setMarka(marka);
        v.setModel(model);
        v.setGodiste(godiste);
        v.setKategorija(kategorija);
        v.setCenaPoDanu(new BigDecimal(cena));
        v.setKilometraza(km);
        v.setStatus(status);
        return vozila.save(v);
    }

    private Kupac kupac(String ime, String prezime, String email, String vozacka, String dug) {
        Kupac k = new Kupac();
        k.setIme(ime);
        k.setPrezime(prezime);
        k.setDatumRodjenja(LocalDate.of(1995, 5, 12));
        k.setTelefon("060 000 0000");
        k.setEmail(email);
        k.setBrojVozackeDozvole(vozacka);
        k.setDug(new BigDecimal(dug));
        return kupci.save(k);
    }

    private Iznajmljivanje rezervacija(Kupac k, Vozilo v, LocalDateTime pocetak, int dana, Zaposleni kreirao) {
        Iznajmljivanje i = new Iznajmljivanje();
        i.setKupac(k);
        i.setVozilo(v);
        i.setKreiraoZaposleni(kreirao);
        i.setDatumKreiranja(pocetak.minusDays(5));
        i.setPocetak(pocetak);
        i.setKraj(pocetak.plusDays(dana));
        i.setCenaPoDanu(v.getCenaPoDanu());
        i.setUkupnaCena(v.getCenaPoDanu().multiply(BigDecimal.valueOf(dana)));
        return iznajmljivanja.save(i);
    }

    private void najam(Kupac k, Vozilo v, Zaposleni z, LocalDateTime pocetak, int dana) {
        Iznajmljivanje i = rezervacija(k, v, pocetak, dana, z);
        i.setStatus(StatusIznajmljivanja.AKTIVAN);
        i.setStvarniPocetak(pocetak);
        k.setVozackaVaziDo(LocalDate.now(sat).plusYears(4));

        Ugovor u = new Ugovor();
        u.setIznajmljivanje(i);
        u.setDatum(pocetak);
        u.setDozvoljenaKilometraza(dana * tarifa.kilometaraPoDanu());
        u.setCenaPoKilometru(tarifa.cenaPoKilometru());
        u.setPotpisan(true);
        ugovori.save(u);
        u.setBroj("%d-%04d".formatted(LocalDate.now(sat).getYear(), u.getId()));

        Uplata up = new Uplata();
        up.setIznajmljivanje(i);
        up.setZaposleni(z);
        up.setIznos(i.getUkupnaCena());
        up.setNacin(NacinPlacanja.KARTICA);
        up.setSvrha(SvrhaUplate.NAJAM);
        up.setVreme(pocetak);
        uplate.save(up);

        PregledVozila p = new PregledVozila();
        p.setIznajmljivanje(i);
        p.setZaposleni(z);
        p.setTip(TipPregleda.PREUZIMANJE);
        p.setDatumVreme(pocetak);
        p.setKilometraza(v.getKilometraza());
        p.setNivoGoriva(8);
        p.setOpremaKompletna(true);
        p.setPotpisan(true);
        pregledi.save(p);
    }
}
