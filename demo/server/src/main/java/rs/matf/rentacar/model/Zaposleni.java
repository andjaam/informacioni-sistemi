package rs.matf.rentacar.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

/** Radnik agencije: zaposleni na šalteru ili mehaničar. */
@Entity
@Getter
@Setter
public class Zaposleni {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String ime;
    @Column(nullable = false)
    private String prezime;
    @Column(nullable = false, unique = true)
    private String email;
    @Column(nullable = false)
    private String lozinkaHash;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Uloga uloga;

    public String punoIme() {
        return ime + " " + prezime;
    }
}
