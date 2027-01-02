package rs.matf.rentacar.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

/** Zapisnik o stanju vozila: jedan pri preuzimanju i jedan pri vraćanju. */
@Entity
@Getter
@Setter
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"iznajmljivanje_id", "tip"}))
public class PregledVozila {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    private Iznajmljivanje iznajmljivanje;
    @ManyToOne(optional = false)
    private Zaposleni zaposleni;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TipPregleda tip;
    private LocalDateTime datumVreme;
    private int kilometraza;
    /** Nivo goriva u osminama rezervoara, od 0 do 8. */
    private int nivoGoriva;
    private boolean opremaKompletna;
    private String napomena;
    private boolean potpisan;

    @OneToMany(mappedBy = "pregled", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private List<Ostecenje> ostecenja = new ArrayList<>();

    public void dodajOstecenje(Ostecenje o) {
        o.setPregled(this);
        ostecenja.add(o);
    }
}
