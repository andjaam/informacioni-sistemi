package rs.matf.rentacar.servis;

import java.time.Clock;
import java.time.LocalDateTime;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import rs.matf.rentacar.model.StatusIznajmljivanja;
import rs.matf.rentacar.repozitorijum.IznajmljivanjeRepozitorijum;
import rs.matf.rentacar.repozitorijum.UgovorRepozitorijum;

/** Automatske provere koje sistem radi svakog minuta. */
@Component
public class PlanerZadataka {
    private final IznajmljivanjeRepozitorijum iznajmljivanja;
    private final UgovorRepozitorijum ugovori;
    private final Tarifa tarifa;
    private final Clock sat;

    PlanerZadataka(IznajmljivanjeRepozitorijum iznajmljivanja, UgovorRepozitorijum ugovori, Tarifa tarifa, Clock sat) {
        this.iznajmljivanja = iznajmljivanja;
        this.ugovori = ugovori;
        this.tarifa = tarifa;
        this.sat = sat;
    }

    @Scheduled(fixedRate = 60_000)
    @Transactional
    public void proveri() {
        LocalDateTime sada = LocalDateTime.now(sat);
        iznajmljivanja.findByStatusAndKrajBefore(StatusIznajmljivanja.AKTIVAN, sada)
                .forEach(i -> i.setStatus(StatusIznajmljivanja.KASNI));

        // Kupac se nije pojavio. Ako je ugovor već napravljen, kupac je na šalteru.
        iznajmljivanja.findByStatusAndPocetakBefore(StatusIznajmljivanja.REZERVISANO, sada.minusHours(tarifa.nedolazakSati()))
                .stream().filter(i -> ugovori.findByIznajmljivanje(i).isEmpty())
                .forEach(i -> {
                    i.setStatus(StatusIznajmljivanja.OTKAZANO);
                    i.setDatumOtkazivanja(sada);
                    i.setRazlogOtkazivanja("Kupac se nije pojavio");
                });
    }
}
