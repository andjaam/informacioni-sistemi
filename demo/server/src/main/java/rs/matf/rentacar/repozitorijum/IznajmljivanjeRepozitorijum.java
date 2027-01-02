package rs.matf.rentacar.repozitorijum;

import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import rs.matf.rentacar.model.Iznajmljivanje;
import rs.matf.rentacar.model.Kupac;
import rs.matf.rentacar.model.StatusIznajmljivanja;

public interface IznajmljivanjeRepozitorijum extends JpaRepository<Iznajmljivanje, Long> {
    List<Iznajmljivanje> findByKupacAndStatusAndPocetakBetweenOrderByPocetak(
            Kupac kupac, StatusIznajmljivanja status, LocalDateTime od, LocalDateTime doVremena);

    List<Iznajmljivanje> findByStatusAndKrajBefore(StatusIznajmljivanja status, LocalDateTime vreme);

    List<Iznajmljivanje> findByStatusAndPocetakBefore(StatusIznajmljivanja status, LocalDateTime vreme);

    List<Iznajmljivanje> findAllByOrderByPocetakDesc();
}
