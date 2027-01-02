package rs.matf.rentacar.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.Getter;
import lombok.Setter;

@Entity
@Getter
@Setter
public class Kupac {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String ime;
    @Column(nullable = false)
    private String prezime;
    private LocalDate datumRodjenja;
    private String telefon;
    @Column(nullable = false, unique = true)
    private String email;

    /** Po ovom broju se kupac pronalazi na šalteru. */
    @Column(nullable = false, unique = true)
    private String brojVozackeDozvole;
    private LocalDate vozackaVaziDo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatusNaloga statusNaloga = StatusNaloga.AKTIVAN;

    /** Neizmireni dodatni troškovi. Dok je veći od nule, nove rezervacije su blokirane. */
    @Column(nullable = false)
    private BigDecimal dug = BigDecimal.ZERO;

    public String punoIme() {
        return ime + " " + prezime;
    }
}
