package rs.matf.rentacar.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Entity
@Getter
@Setter
public class Ugovor {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true)
    private String broj;
    @OneToOne(optional = false)
    private Iznajmljivanje iznajmljivanje;
    private LocalDateTime datum;
    private int dozvoljenaKilometraza;
    private BigDecimal cenaPoKilometru;
    private boolean potpisan;
}
