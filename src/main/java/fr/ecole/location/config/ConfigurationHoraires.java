package fr.ecole.location.config;

import java.time.Clock;
import java.time.ZoneId;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration(proxyBeanMethods = false)
@EnableScheduling
class ConfigurationHoraires {
    @Bean
    Clock horloge() {
        return Clock.systemUTC();
    }

    @Bean
    ZoneId zoneAgence(@Value("${location.zone}") String zone) {
        return ZoneId.of(zone);
    }
}
