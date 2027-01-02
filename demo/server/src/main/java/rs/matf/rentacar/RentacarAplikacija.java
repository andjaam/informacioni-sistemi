package rs.matf.rentacar;

import java.time.Clock;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.context.annotation.Bean;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@ConfigurationPropertiesScan
@EnableScheduling
public class RentacarAplikacija {
    public static void main(String[] args) {
        SpringApplication.run(RentacarAplikacija.class, args);
    }

    @Bean
    Clock sat() {
        return Clock.systemDefaultZone();
    }
}
