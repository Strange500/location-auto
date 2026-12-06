package fr.ecole.location;

import java.time.Clock;
import java.time.ZoneId;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class LocationAutoApplication {
    public static void main(String[] args) {
        SpringApplication.run(LocationAutoApplication.class, args);
    }

    @Bean
    Clock horloge() {
        return Clock.systemUTC();
    }

    @Bean
    ZoneId zoneAgence(@Value("${location.zone}") String zone) {
        return ZoneId.of(zone);
    }
}
