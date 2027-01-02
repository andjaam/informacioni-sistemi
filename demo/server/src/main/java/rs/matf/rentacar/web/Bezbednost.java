package rs.matf.rentacar.web;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import java.security.SecureRandom;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.web.SecurityFilterChain;

/** Svaki zahtev ka /api proverava token i ulogu. Šalterske radnje sme samo zaposleni. */
@Configuration
public class Bezbednost {

    @Bean
    SecurityFilterChain filter(HttpSecurity http) throws Exception {
        return http
                // Token se šalje u zaglavlju, a ne u kolačiću, pa CSRF napad nije moguć.
                .csrf(c -> c.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(a -> a
                        .requestMatchers("/api/prijava").permitAll()
                        .requestMatchers("/api/**").hasAuthority("SCOPE_ZAPOSLENI")
                        .anyRequest().permitAll())
                .oauth2ResourceServer(o -> o.jwt(j -> { }))
                .build();
    }

    /** Ključ se pravi pri pokretanju, pa se ne čuva u repozitorijumu. Posle restarta je potrebna nova prijava. */
    @Bean
    SecretKey kljuc() {
        byte[] b = new byte[32];
        new SecureRandom().nextBytes(b);
        return new SecretKeySpec(b, "HmacSHA256");
    }

    @Bean
    JwtEncoder jwtEncoder(SecretKey kljuc) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(kljuc));
    }

    @Bean
    JwtDecoder jwtDecoder(SecretKey kljuc) {
        return NimbusJwtDecoder.withSecretKey(kljuc).macAlgorithm(MacAlgorithm.HS256).build();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
