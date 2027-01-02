package rs.matf.rentacar.servis;

import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import rs.matf.rentacar.model.Zaposleni;
import rs.matf.rentacar.repozitorijum.ZaposleniRepozitorijum;

/** Zaposleni koji je prijavljen i šalje zahtev. */
@Component
public class TrenutniZaposleni {
    private final ZaposleniRepozitorijum zaposleni;

    TrenutniZaposleni(ZaposleniRepozitorijum zaposleni) {
        this.zaposleni = zaposleni;
    }

    public Zaposleni vrati() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return zaposleni.findByEmailIgnoreCase(email).orElseThrow();
    }
}
