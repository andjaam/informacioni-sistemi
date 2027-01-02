package rs.matf.rentacar.web;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import rs.matf.rentacar.model.Zaposleni;
import rs.matf.rentacar.repozitorijum.ZaposleniRepozitorijum;

@RestController
public class PrijavaKontroler {
    record Zahtev(@NotBlank String email, @NotBlank String lozinka) {
    }

    record Odgovor(String token, String ime, String uloga) {
    }

    private final ZaposleniRepozitorijum zaposleni;
    private final PasswordEncoder lozinke;
    private final JwtEncoder tokeni;

    PrijavaKontroler(ZaposleniRepozitorijum zaposleni, PasswordEncoder lozinke, JwtEncoder tokeni) {
        this.zaposleni = zaposleni;
        this.lozinke = lozinke;
        this.tokeni = tokeni;
    }

    @PostMapping("/api/prijava")
    Odgovor prijavi(@Valid @RequestBody Zahtev z) {
        Zaposleni r = zaposleni.findByEmailIgnoreCase(z.email().trim())
                .filter(x -> lozinke.matches(z.lozinka(), x.getLozinkaHash()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Prijava nije uspela. Proverite podatke."));
        Instant sada = Instant.now();
        JwtClaimsSet podaci = JwtClaimsSet.builder().subject(r.getEmail()).issuedAt(sada)
                .expiresAt(sada.plus(8, ChronoUnit.HOURS)).claim("scope", r.getUloga().name()).build();
        String token = tokeni.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), podaci))
                .getTokenValue();
        return new Odgovor(token, r.punoIme(), r.getUloga().name());
    }
}
