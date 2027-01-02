package rs.matf.rentacar.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Getter
@Setter
public class KategorijaVozila {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String naziv;

    /** Veći broj je viša kategorija. Koristi se pri izboru zamenskog vozila. */
    private int rang;
}
