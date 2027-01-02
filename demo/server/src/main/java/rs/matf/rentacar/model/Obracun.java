package rs.matf.rentacar.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;

/** Obračun dodatnih troškova pri vraćanju vozila. */
@Entity
@Getter
@Setter
public class Obracun {
    public enum Ishod { NEIZMIREN, BEZ_TROSKOVA, NAPLACEN, DUG }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(optional = false)
    private Iznajmljivanje iznajmljivanje;
    private long minutaKasnjenja;
    private BigDecimal penal;
    private BigDecimal gorivo;
    private int prekoraceniKilometri;
    private BigDecimal kilometraza;
    private BigDecimal steta;
    private BigDecimal ukupno;
    @Enumerated(EnumType.STRING)
    private Ishod ishod = Ishod.NEIZMIREN;
    private String napomena;
}
