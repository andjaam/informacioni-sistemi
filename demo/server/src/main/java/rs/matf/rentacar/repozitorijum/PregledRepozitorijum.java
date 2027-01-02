package rs.matf.rentacar.repozitorijum;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import rs.matf.rentacar.model.Iznajmljivanje;
import rs.matf.rentacar.model.PregledVozila;
import rs.matf.rentacar.model.TipPregleda;

public interface PregledRepozitorijum extends JpaRepository<PregledVozila, Long> {
    Optional<PregledVozila> findByIznajmljivanjeAndTip(Iznajmljivanje i, TipPregleda tip);
}
