package rs.matf.rentacar.servis;

import static rs.matf.rentacar.servis.PoslovnaGreska.proveri;

import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import rs.matf.rentacar.model.*;
import rs.matf.rentacar.repozitorijum.*;
import rs.matf.rentacar.servis.Prikazi.*;

/** Čitanje najmova i njihov prikaz. Koriste ga preuzimanje i vraćanje. */
@Service
@Transactional(readOnly = true)
public class NajamServis {
    private final IznajmljivanjeRepozitorijum iznajmljivanja;
    private final UgovorRepozitorijum ugovori;
    private final UplataRepozitorijum uplate;
    private final PregledRepozitorijum pregledi;
    private final ObracunRepozitorijum obracuni;
    private final NalogRepozitorijum nalozi;

    NajamServis(IznajmljivanjeRepozitorijum iznajmljivanja, UgovorRepozitorijum ugovori, UplataRepozitorijum uplate,
                PregledRepozitorijum pregledi, ObracunRepozitorijum obracuni, NalogRepozitorijum nalozi) {
        this.iznajmljivanja = iznajmljivanja;
        this.ugovori = ugovori;
        this.uplate = uplate;
        this.pregledi = pregledi;
        this.obracuni = obracuni;
        this.nalozi = nalozi;
    }

    public Iznajmljivanje nadji(Long id) {
        return iznajmljivanja.findById(id).orElseThrow(() -> new PoslovnaGreska("Najam ne postoji."));
    }

    public Ugovor ugovor(Iznajmljivanje i) {
        return ugovori.findByIznajmljivanje(i)
                .orElseThrow(() -> new PoslovnaGreska("Ugovor još nije napravljen. Prvo proverite dokumenta."));
    }

    public Uplata uplata(Iznajmljivanje i, SvrhaUplate svrha) {
        return uplate.findByIznajmljivanjeAndSvrha(i, svrha)
                .orElseThrow(() -> new PoslovnaGreska("Uplata nije evidentirana."));
    }

    public PregledVozila pregled(Iznajmljivanje i, TipPregleda tip) {
        return pregledi.findByIznajmljivanjeAndTip(i, tip)
                .orElseThrow(() -> new PoslovnaGreska("Zapisnik o stanju vozila nije unet."));
    }

    public Obracun obracun(Iznajmljivanje i) {
        return obracuni.findByIznajmljivanje(i)
                .orElseThrow(() -> new PoslovnaGreska("Troškovi još nisu obračunati."));
    }

    public NajamPrikaz prikazi(Long id) {
        return prikazi(nadji(id));
    }

    public NajamPrikaz nadjiPoUgovoru(String broj) {
        Ugovor u = ugovori.findByBroj(broj.trim())
                .orElseThrow(() -> new PoslovnaGreska("Ne postoji ugovor sa brojem " + broj.trim() + "."));
        StatusIznajmljivanja s = u.getIznajmljivanje().getStatus();
        proveri(s == StatusIznajmljivanja.AKTIVAN || s == StatusIznajmljivanja.KASNI,
                "Najam po ovom ugovoru nije u toku (status " + s + ").");
        return prikazi(u.getIznajmljivanje());
    }

    public List<NajamPrikaz> svi() {
        return iznajmljivanja.findAllByOrderByPocetakDesc().stream().map(this::prikazi).toList();
    }

    public NajamPrikaz prikazi(Iznajmljivanje i) {
        return new NajamPrikaz(i.getId(), i.getStatus(), KupacPrikaz.od(i.getKupac()), VoziloPrikaz.od(i.getVozilo()),
                i.getPocetak(), i.getKraj(), i.getStvarnoVracanje(), Tarifa.brojDana(i.getPocetak(), i.getKraj()),
                i.getCenaPoDanu(), i.getUkupnaCena(), i.getRazlogOtkazivanja(),
                ugovori.findByIznajmljivanje(i).map(u -> new UgovorPrikaz(u.getBroj(), u.getDozvoljenaKilometraza(),
                        u.getCenaPoKilometru(), u.isPotpisan())).orElse(null),
                uplate.findByIznajmljivanjeAndSvrha(i, SvrhaUplate.NAJAM).map(Uplata::getNacin).orElse(null),
                prikaz(i, TipPregleda.PREUZIMANJE), prikaz(i, TipPregleda.VRACANJE),
                obracuni.findByIznajmljivanje(i).map(o -> new ObracunPrikaz(o.getMinutaKasnjenja(), o.getPenal(),
                        o.getGorivo(), o.getPrekoraceniKilometri(), o.getKilometraza(), o.getSteta(), o.getUkupno(),
                        o.getIshod())).orElse(null),
                nalozi.findByIznajmljivanje(i).map(NalogZaPopravku::getId).orElse(null));
    }

    private PregledPrikaz prikaz(Iznajmljivanje i, TipPregleda tip) {
        return pregledi.findByIznajmljivanjeAndTip(i, tip)
                .map(p -> new PregledPrikaz(p.getDatumVreme(), p.getKilometraza(), p.getNivoGoriva(),
                        p.isOpremaKompletna(), p.getNapomena(), p.isPotpisan(),
                        p.getOstecenja().stream().map(o -> new OstecenjePrikaz(o.getOpis(), o.getIznosStete())).toList()))
                .orElse(null);
    }
}
