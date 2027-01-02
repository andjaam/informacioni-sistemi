package rs.matf.rentacar.repozitorijum;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import rs.matf.rentacar.model.Iznajmljivanje;
import rs.matf.rentacar.model.Obracun;

public interface ObracunRepozitorijum extends JpaRepository<Obracun, Long> {
    Optional<Obracun> findByIznajmljivanje(Iznajmljivanje i);
}
