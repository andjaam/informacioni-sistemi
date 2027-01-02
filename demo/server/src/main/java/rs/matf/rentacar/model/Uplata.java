package rs.matf.rentacar.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

/** Uplata za koju je izdat račun. */
@Entity
@Getter
@Setter
public class Uplata {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    private Iznajmljivanje iznajmljivanje;
    @ManyToOne(optional = false)
    private Zaposleni zaposleni;
    @Column(nullable = false)
    private BigDecimal iznos;
    @Enumerated(EnumType.STRING)
    private NacinPlacanja nacin;
    @Enumerated(EnumType.STRING)
    private SvrhaUplate svrha;
    private LocalDateTime vreme;
}
