package rs.matf.rentacar.repozitorijum;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import rs.matf.rentacar.model.Kupac;

public interface KupacRepozitorijum extends JpaRepository<Kupac, Long> {
    Optional<Kupac> findByBrojVozackeDozvole(String broj);

    boolean existsByEmailIgnoreCase(String email);
}
