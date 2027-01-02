package rs.matf.rentacar.web;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import rs.matf.rentacar.model.NacinPlacanja;
import rs.matf.rentacar.servis.*;
import rs.matf.rentacar.servis.Prikazi.NajamPrikaz;
import rs.matf.rentacar.servis.Prikazi.VoziloPrikaz;
import rs.matf.rentacar.servis.VracanjeServis.NovoOstecenje;

/** Koraci preuzimanja i vraćanja. Svaki poziv vraća novo stanje najma. */
@RestController
@RequestMapping("/api/najmovi")
public class NajamKontroler {
    record Razlog(@NotBlank String razlog) {
    }

    record Zamena(@NotNull Long voziloId) {
    }

    record Dokumenta(@NotNull LocalDate vozackaVaziDo, boolean dokumentaIspravna) {
    }

    record Placanje(@NotNull NacinPlacanja nacin) {
    }

    record Zapisnik(@NotNull @Min(0) Integer kilometraza, @NotNull @Min(0) @Max(8) Integer nivoGoriva,
                    boolean opremaKompletna, @Size(max = 250) String napomena,
                    @NotNull List<@NotBlank @Size(max = 250) String> ostecenja) {
    }

    record Steta(@NotBlank @Size(max = 250) String opis, @NotNull @DecimalMin("0") BigDecimal procena) {
    }

    record ZapisnikVracanja(@NotNull LocalDateTime vreme, @NotNull @Min(0) Integer kilometraza,
                            @NotNull @Min(0) @Max(8) Integer nivoGoriva, boolean opremaKompletna,
                            @Size(max = 250) String napomena, @NotNull List<@Valid Steta> novaOstecenja,
                            Long mehanicarId) {
    }

    private final NajamServis najmovi;
    private final RezervacijaServis rezervacije;
    private final PreuzimanjeServis preuzimanje;
    private final VracanjeServis vracanje;
    private final DokumentServis dokumenti;

    NajamKontroler(NajamServis najmovi, RezervacijaServis rezervacije, PreuzimanjeServis preuzimanje,
                   VracanjeServis vracanje, DokumentServis dokumenti) {
        this.najmovi = najmovi;
        this.rezervacije = rezervacije;
        this.preuzimanje = preuzimanje;
        this.vracanje = vracanje;
        this.dokumenti = dokumenti;
    }

    @GetMapping("/{id}")
    NajamPrikaz jedan(@PathVariable Long id) {
        return najmovi.prikazi(id);
    }

    @GetMapping(value = "/{id}/dokumenti/{vrsta}", produces = MediaType.APPLICATION_PDF_VALUE)
    byte[] dokument(@PathVariable Long id, @PathVariable String vrsta) {
        return dokumenti.napravi(id, vrsta);
    }

    // ---- preuzimanje
    @PostMapping("/{id}/otkazivanje")
    NajamPrikaz otkazi(@PathVariable Long id, @Valid @RequestBody Razlog z) {
        return rezervacije.otkazi(id, z.razlog());
    }

    @GetMapping("/{id}/zamenska-vozila")
    List<VoziloPrikaz> zamenska(@PathVariable Long id) {
        return rezervacije.zamenska(id);
    }

    @PostMapping("/{id}/zamena")
    NajamPrikaz zameni(@PathVariable Long id, @Valid @RequestBody Zamena z) {
        return rezervacije.zameni(id, z.voziloId());
    }

    @PostMapping("/{id}/dokumenta")
    NajamPrikaz dokumenta(@PathVariable Long id, @Valid @RequestBody Dokumenta z) {
        return preuzimanje.potvrdiDokumenta(id, z.vozackaVaziDo(), z.dokumentaIspravna());
    }

    @PostMapping("/{id}/uplata")
    NajamPrikaz uplata(@PathVariable Long id, @Valid @RequestBody Placanje z) {
        return preuzimanje.evidentirajUplatu(id, z.nacin());
    }

    @PostMapping("/{id}/potpis-ugovora")
    NajamPrikaz potpisUgovora(@PathVariable Long id) {
        return preuzimanje.potpisiUgovor(id);
    }

    @PostMapping("/{id}/zapisnik")
    NajamPrikaz zapisnik(@PathVariable Long id, @Valid @RequestBody Zapisnik z) {
        return preuzimanje.sacuvajZapisnik(id, z.kilometraza(), z.nivoGoriva(), z.opremaKompletna(), z.napomena(),
                z.ostecenja());
    }

    @PostMapping("/{id}/potpis-zapisnika")
    NajamPrikaz potpisZapisnika(@PathVariable Long id) {
        return preuzimanje.potpisiZapisnik(id);
    }

    @PostMapping("/{id}/primopredaja")
    NajamPrikaz primopredaja(@PathVariable Long id) {
        return preuzimanje.potvrdiPrimopredaju(id);
    }

    // ---- vraćanje
    @GetMapping("/po-ugovoru")
    NajamPrikaz poUgovoru(@RequestParam String broj) {
        return najmovi.nadjiPoUgovoru(broj);
    }

    @PostMapping("/{id}/vracanje/zapisnik")
    NajamPrikaz zapisnikVracanja(@PathVariable Long id, @Valid @RequestBody ZapisnikVracanja z) {
        List<NovoOstecenje> nova = z.novaOstecenja().stream().map(s -> new NovoOstecenje(s.opis(), s.procena())).toList();
        return vracanje.sacuvajZapisnik(id, z.vreme(), z.kilometraza(), z.nivoGoriva(), z.opremaKompletna(),
                z.napomena(), nova, z.mehanicarId());
    }

    @PostMapping("/{id}/vracanje/uplata")
    NajamPrikaz uplataTroskova(@PathVariable Long id, @Valid @RequestBody Placanje z) {
        return vracanje.evidentirajUplatu(id, z.nacin());
    }

    @PostMapping("/{id}/vracanje/dug")
    NajamPrikaz dug(@PathVariable Long id, @Valid @RequestBody Razlog z) {
        return vracanje.evidentirajDug(id, z.razlog());
    }

    @PostMapping("/{id}/vracanje/potpis")
    NajamPrikaz potpisVracanja(@PathVariable Long id) {
        return vracanje.potpisiZapisnik(id);
    }

    @PostMapping("/{id}/vracanje/zatvaranje")
    NajamPrikaz zatvori(@PathVariable Long id) {
        return vracanje.zatvori(id);
    }
}
