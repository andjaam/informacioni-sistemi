package rs.matf.rentacar.web;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.web.bind.annotation.*;
import rs.matf.rentacar.model.KategorijaVozila;
import rs.matf.rentacar.model.Uloga;
import rs.matf.rentacar.repozitorijum.*;
import rs.matf.rentacar.servis.NajamServis;
import rs.matf.rentacar.servis.Prikazi.*;
import rs.matf.rentacar.servis.RezervacijaServis;
import rs.matf.rentacar.servis.RezervacijaServis.NoviKupac;

/** Pretrage, šifarnici i rezervacija na šalteru. */
@RestController
@RequestMapping("/api")
public class PoslovnicaKontroler {
    record NovaRezervacija(Long kupacId, NoviKupac noviKupac, Long voziloId, LocalDateTime pocetak, LocalDateTime kraj) {
    }

    record Mehanicar(Long id, String ime) {
    }

    record NalogPrikaz(Long id, String vozilo, String opis, BigDecimal procena, String mehanicar, String status) {
    }

    private final RezervacijaServis rezervacije;
    private final NajamServis najmovi;
    private final VoziloRepozitorijum vozila;
    private final KategorijaRepozitorijum kategorije;
    private final ZaposleniRepozitorijum radnici;
    private final NalogRepozitorijum nalozi;

    PoslovnicaKontroler(RezervacijaServis rezervacije, NajamServis najmovi, VoziloRepozitorijum vozila,
                        KategorijaRepozitorijum kategorije, ZaposleniRepozitorijum radnici, NalogRepozitorijum nalozi) {
        this.rezervacije = rezervacije;
        this.najmovi = najmovi;
        this.vozila = vozila;
        this.kategorije = kategorije;
        this.radnici = radnici;
        this.nalozi = nalozi;
    }

    @GetMapping("/kupci")
    PretragaKupca pronadji(@RequestParam String vozacka) {
        return rezervacije.pronadji(vozacka);
    }

    @GetMapping("/ponuda")
    List<PonudaPrikaz> ponuda(@RequestParam LocalDateTime pocetak, @RequestParam LocalDateTime kraj,
                              @RequestParam(required = false) String kategorija,
                              @RequestParam(required = false) String marka,
                              @RequestParam(required = false) BigDecimal maksimalnaCena) {
        return rezervacije.ponuda(pocetak, kraj, kategorija, marka, maksimalnaCena);
    }

    @PostMapping("/rezervacije")
    NajamPrikaz rezervisi(@RequestBody NovaRezervacija z) {
        return rezervacije.rezervisi(z.kupacId(), z.noviKupac(), z.voziloId(), z.pocetak(), z.kraj());
    }

    @GetMapping("/najmovi")
    List<NajamPrikaz> najmovi() {
        return najmovi.svi();
    }

    @GetMapping("/vozila")
    List<VoziloPrikaz> vozila() {
        return vozila.findAll().stream().map(VoziloPrikaz::od).toList();
    }

    @GetMapping("/kategorije")
    List<String> kategorije() {
        return kategorije.findAllByOrderByRang().stream().map(KategorijaVozila::getNaziv).toList();
    }

    @GetMapping("/mehanicari")
    List<Mehanicar> mehanicari() {
        return radnici.findByUloga(Uloga.MEHANICAR).stream().map(z -> new Mehanicar(z.getId(), z.punoIme())).toList();
    }

    @GetMapping("/nalozi")
    List<NalogPrikaz> nalozi() {
        return nalozi.findAllByOrderByIdDesc().stream().map(n -> new NalogPrikaz(n.getId(),
                n.getVozilo().naziv() + ", " + n.getVozilo().getRegistarskaOznaka(), n.getOpis(), n.getProcenaTroska(),
                n.getMehanicar() == null ? null : n.getMehanicar().punoIme(), n.getStatus().name())).toList();
    }
}
