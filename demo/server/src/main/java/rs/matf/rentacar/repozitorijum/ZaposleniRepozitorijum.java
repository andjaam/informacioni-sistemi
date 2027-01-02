package rs.matf.rentacar.repozitorijum;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import rs.matf.rentacar.model.Uloga;
import rs.matf.rentacar.model.Zaposleni;

public interface ZaposleniRepozitorijum extends JpaRepository<Zaposleni, Long> {
    Optional<Zaposleni> findByEmailIgnoreCase(String email);

    List<Zaposleni> findByUloga(Uloga uloga);
}
