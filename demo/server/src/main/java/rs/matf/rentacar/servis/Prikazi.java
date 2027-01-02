package rs.matf.rentacar.servis;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import rs.matf.rentacar.model.*;

/** Podaci koje server šalje aplikaciji za poslovnicu. */
public final class Prikazi {
    private Prikazi() {
    }

    public record KupacPrikaz(Long id, String ime, String prezime, String telefon, String email,
                              String brojVozackeDozvole, LocalDate vozackaVaziDo, BigDecimal dug) {
        static KupacPrikaz od(Kupac k) {
            return new KupacPrikaz(k.getId(), k.getIme(), k.getPrezime(), k.getTelefon(), k.getEmail(),
                    k.getBrojVozackeDozvole(), k.getVozackaVaziDo(), k.getDug());
        }
    }

    public record VoziloPrikaz(Long id, String registarskaOznaka, String naziv, int godiste, String kategorija,
                               BigDecimal cenaPoDanu, int kilometraza, StatusVozila status) {
        public static VoziloPrikaz od(Vozilo v) {
            return new VoziloPrikaz(v.getId(), v.getRegistarskaOznaka(), v.naziv(), v.getGodiste(),
                    v.getKategorija().getNaziv(), v.getCenaPoDanu(), v.getKilometraza(), v.getStatus());
        }
    }

    public record PonudaPrikaz(VoziloPrikaz vozilo, long brojDana, BigDecimal ukupno) {
    }

    public record UgovorPrikaz(String broj, int dozvoljenaKilometraza, BigDecimal cenaPoKilometru, boolean potpisan) {
    }

    public record OstecenjePrikaz(String opis, BigDecimal iznosStete) {
    }

    public record PregledPrikaz(LocalDateTime datumVreme, int kilometraza, int nivoGoriva, boolean opremaKompletna,
                                String napomena, boolean potpisan, List<OstecenjePrikaz> ostecenja) {
    }

    public record ObracunPrikaz(long minutaKasnjenja, BigDecimal penal, BigDecimal gorivo, int prekoraceniKilometri,
                                BigDecimal kilometraza, BigDecimal steta, BigDecimal ukupno, Obracun.Ishod ishod) {
    }

    /** Celo stanje jednog najma. Iz njega ekran zna koji je sledeći korak. */
    public record NajamPrikaz(Long id, StatusIznajmljivanja status, KupacPrikaz kupac, VoziloPrikaz vozilo,
                              LocalDateTime pocetak, LocalDateTime kraj, LocalDateTime stvarnoVracanje, long brojDana,
                              BigDecimal cenaPoDanu, BigDecimal ukupnaCena, String razlogOtkazivanja,
                              UgovorPrikaz ugovor, NacinPlacanja uplata, PregledPrikaz preuzimanje,
                              PregledPrikaz vracanje, ObracunPrikaz obracun, Long nalogZaPopravku) {
    }

    /** Rezultat pretrage po broju vozačke dozvole. Kupac je null ako ne postoji u sistemu. */
    public record PretragaKupca(KupacPrikaz kupac, List<NajamPrikaz> rezervacije) {
    }
}
