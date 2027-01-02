package rs.matf.rentacar.repozitorijum;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import rs.matf.rentacar.model.KategorijaVozila;

public interface KategorijaRepozitorijum extends JpaRepository<KategorijaVozila, Long> {
    List<KategorijaVozila> findAllByOrderByRang();
}
