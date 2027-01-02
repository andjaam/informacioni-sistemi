package rs.matf.rentacar;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import rs.matf.rentacar.servis.Tarifa;

class TarifaTest {
    private final Tarifa tarifa = new Tarifa(59, new BigDecimal("0.15"), 4, new BigDecimal("7.50"), 200,
            new BigDecimal("0.10"), 2);

    @ParameterizedTest
    @CsvSource({"0, 0.00", "59, 0.00", "60, 6.75", "119, 6.75", "120, 13.50", "150, 13.50", "240, 27.00",
            "241, 45.00", "1440, 45.00", "1441, 90.00"})
    void penalZaKasnjenje(long minuta, BigDecimal ocekivano) {
        assertEquals(ocekivano, tarifa.penal(minuta, new BigDecimal("45")));
    }

    @Test
    void gorivoSeNaplacujeSamoAkoNedostaje() {
        assertEquals(new BigDecimal("15.00"), tarifa.gorivo(8, 6));
        assertEquals(new BigDecimal("0.00"), tarifa.gorivo(4, 8));
    }

    @Test
    void zapocetiDanSeRacunaKaoCeo() {
        LocalDateTime p = LocalDateTime.of(2027, 1, 10, 10, 0);
        assertEquals(3, Tarifa.brojDana(p, p.plusDays(3)));
        assertEquals(4, Tarifa.brojDana(p, p.plusDays(3).plusMinutes(1)));
        assertEquals(1, Tarifa.brojDana(p, p.plusHours(2)));
    }
}
