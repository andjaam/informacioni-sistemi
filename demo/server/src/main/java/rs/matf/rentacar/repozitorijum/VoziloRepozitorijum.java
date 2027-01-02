package rs.matf.rentacar.repozitorijum;

import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import rs.matf.rentacar.model.Vozilo;

public interface VoziloRepozitorijum extends JpaRepository<Vozilo, Long> {

    /** Zaključava vozilo do kraja transakcije, da ga dva šaltera ne bi rezervisala istovremeno. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select v from Vozilo v where v.id = :id")
    Optional<Vozilo> nadjiZaIzmenu(Long id);

    /**
     * Vozila koja nisu u kvaru ni povučena i koja u traženom periodu nemaju rezervaciju ni najam.
     * Vozilo čiji najam kasni smatra se zauzetim, jer se ne zna kada će se vratiti.
     */
    @Query("""
            select v from Vozilo v
            where v.status not in (NEISPRAVNO, DEAKTIVIRANO)
              and not exists (
                select i.id from Iznajmljivanje i
                where i.vozilo = v
                  and (i.status = KASNI
                       or (i.status in (REZERVISANO, AKTIVAN) and i.pocetak < :kraj and i.kraj > :pocetak)))
            order by v.cenaPoDanu, v.marka
            """)
    List<Vozilo> slobodna(LocalDateTime pocetak, LocalDateTime kraj);
}
