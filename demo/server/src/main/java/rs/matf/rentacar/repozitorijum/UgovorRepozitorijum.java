package rs.matf.rentacar.repozitorijum;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import rs.matf.rentacar.model.Iznajmljivanje;
import rs.matf.rentacar.model.Ugovor;

public interface UgovorRepozitorijum extends JpaRepository<Ugovor, Long> {
    Optional<Ugovor> findByBroj(String broj);

    Optional<Ugovor> findByIznajmljivanje(Iznajmljivanje i);
}
