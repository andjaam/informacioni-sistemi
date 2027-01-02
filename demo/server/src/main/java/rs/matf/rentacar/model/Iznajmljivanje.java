package rs.matf.rentacar.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

/** Rezervacija koja pri primopredaji vozila postaje najam. */
@Entity
@Getter
@Setter
public class Iznajmljivanje {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    private Kupac kupac;
    @ManyToOne(optional = false)
    private Vozilo vozilo;
    /** Prazno ako je kupac sam napravio rezervaciju preko interneta. */
    @ManyToOne
    private Zaposleni kreiraoZaposleni;

    private LocalDateTime datumKreiranja;
    @Column(nullable = false)
    private LocalDateTime pocetak;
    @Column(nullable = false)
    private LocalDateTime kraj;
    private LocalDateTime stvarniPocetak;
    private LocalDateTime stvarnoVracanje;

    @Column(nullable = false)
    private BigDecimal cenaPoDanu;
    @Column(nullable = false)
    private BigDecimal ukupnaCena;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatusIznajmljivanja status = StatusIznajmljivanja.REZERVISANO;

    private LocalDateTime datumOtkazivanja;
    private String razlogOtkazivanja;
}
