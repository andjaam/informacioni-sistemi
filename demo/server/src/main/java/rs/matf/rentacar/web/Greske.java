package rs.matf.rentacar.web;

import java.util.Map;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;
import rs.matf.rentacar.servis.PoslovnaGreska;

/** Sve greške se vraćaju u obliku {"poruka": "..."}. */
@RestControllerAdvice
public class Greske {
    @ExceptionHandler(PoslovnaGreska.class)
    ResponseEntity<Map<String, String>> poslovna(PoslovnaGreska g) {
        return odgovor(HttpStatus.CONFLICT, g.getMessage());
    }

    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<Map<String, String>> status(ResponseStatusException g) {
        return ResponseEntity.status(g.getStatusCode()).body(Map.of("poruka", String.valueOf(g.getReason())));
    }

    @ExceptionHandler({MethodArgumentNotValidException.class, HttpMessageNotReadableException.class})
    ResponseEntity<Map<String, String>> neispravno(Exception g) {
        return odgovor(HttpStatus.BAD_REQUEST, "Podaci nisu ispravni ili nisu potpuni.");
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<Map<String, String>> baza(DataIntegrityViolationException g) {
        return odgovor(HttpStatus.CONFLICT, "Podaci su u međuvremenu promenjeni. Pokušajte ponovo.");
    }

    private static ResponseEntity<Map<String, String>> odgovor(HttpStatus s, String poruka) {
        return ResponseEntity.status(s).body(Map.of("poruka", poruka));
    }
}
