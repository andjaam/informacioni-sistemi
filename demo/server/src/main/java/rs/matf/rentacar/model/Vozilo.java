package rs.matf.rentacar.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;

@Entity
@Getter
@Setter
public class Vozilo {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String registarskaOznaka;
    private String marka;
    private String model;
    private int godiste;
    @ManyToOne(optional = false)
    private KategorijaVozila kategorija;
    @Column(nullable = false)
    private BigDecimal cenaPoDanu;
    private int kilometraza;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatusVozila status = StatusVozila.DOSTUPNO;

    public String naziv() {
        return marka + " " + model;
    }
}
