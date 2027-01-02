package rs.matf.rentacar.servis;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Pravila za obračun cene, penala i dodatnih troškova. Vrednosti su u application.properties. */
@ConfigurationProperties("agencija")
public record Tarifa(
        int tolerancijaMinuta,
        BigDecimal penalPoSatu,
        int dodatniDanPosleSati,
        BigDecimal gorivoPoOsmini,
        int kilometaraPoDanu,
        BigDecimal cenaPoKilometru,
        int nedolazakSati) {

    /** Započeti dan se računa kao ceo. */
    public static long brojDana(LocalDateTime pocetak, LocalDateTime kraj) {
        return Math.max(1, zaokruziNagore(Duration.between(pocetak, kraj).toMinutes(), 24 * 60));
    }

    /**
     * Kašnjenje do 59 minuta se ne naplaćuje. Svaki započeti sat preko toga je 15% dnevne cene,
     * a kašnjenje duže od 4 sata naplaćuje se kao dodatni dan (svaki započeti dan kašnjenja).
     */
    public BigDecimal penal(long minutaKasnjenja, BigDecimal cenaPoDanu) {
        if (minutaKasnjenja <= tolerancijaMinuta) {
            return iznos(BigDecimal.ZERO);
        }
        if (minutaKasnjenja > dodatniDanPosleSati * 60L) {
            return iznos(cenaPoDanu.multiply(BigDecimal.valueOf(zaokruziNagore(minutaKasnjenja, 24 * 60))));
        }
        long sati = zaokruziNagore(minutaKasnjenja - tolerancijaMinuta, 60);
        return iznos(cenaPoDanu.multiply(penalPoSatu).multiply(BigDecimal.valueOf(sati)));
    }

    /** Pravilo "pun-pun": naplaćuje se gorivo koje nedostaje u odnosu na preuzimanje. */
    public BigDecimal gorivo(int osminaPriPreuzimanju, int osminaPriVracanju) {
        return iznos(gorivoPoOsmini.multiply(
                BigDecimal.valueOf(Math.max(0, osminaPriPreuzimanju - osminaPriVracanju))));
    }

    static BigDecimal iznos(BigDecimal b) {
        return b.setScale(2, RoundingMode.HALF_UP);
    }

    private static long zaokruziNagore(long a, long b) {
        return (a + b - 1) / b;
    }
}
