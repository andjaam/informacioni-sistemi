package rs.matf.rentacar.repozitorijum;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import rs.matf.rentacar.model.Iznajmljivanje;
import rs.matf.rentacar.model.NalogZaPopravku;

public interface NalogRepozitorijum extends JpaRepository<NalogZaPopravku, Long> {
    Optional<NalogZaPopravku> findByIznajmljivanje(Iznajmljivanje i);

    List<NalogZaPopravku> findAllByOrderByIdDesc();
}
