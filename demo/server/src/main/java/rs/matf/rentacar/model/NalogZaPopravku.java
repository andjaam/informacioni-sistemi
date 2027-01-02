package rs.matf.rentacar.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Entity
@Getter
@Setter
public class NalogZaPopravku {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    private Vozilo vozilo;
    @ManyToOne
    private Iznajmljivanje iznajmljivanje;
    /** Mehaničar koji je procenio oštećenje. */
    @ManyToOne
    private Zaposleni mehanicar;
    private LocalDateTime otvoren;
    @Column(length = 1000)
    private String opis;
    private BigDecimal procenaTroska;
    @Enumerated(EnumType.STRING)
    private StatusPopravke status = StatusPopravke.OTVOREN;
}
