package rs.matf.rentacar.repozitorijum;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import rs.matf.rentacar.model.Iznajmljivanje;
import rs.matf.rentacar.model.SvrhaUplate;
import rs.matf.rentacar.model.Uplata;

public interface UplataRepozitorijum extends JpaRepository<Uplata, Long> {
    Optional<Uplata> findByIznajmljivanjeAndSvrha(Iznajmljivanje i, SvrhaUplate svrha);
}
