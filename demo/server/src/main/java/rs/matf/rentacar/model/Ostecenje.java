package rs.matf.rentacar.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;

@Entity
@Getter
@Setter
public class Ostecenje {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    private PregledVozila pregled;
    @Column(nullable = false)
    private String opis;
    /** Procena mehaničara. Za ranija oštećenja, popisana pri preuzimanju, iznos je nula. */
    @Column(nullable = false)
    private BigDecimal iznosStete = BigDecimal.ZERO;
}
