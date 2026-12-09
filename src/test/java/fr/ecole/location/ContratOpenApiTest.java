package fr.ecole.location;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import fr.ecole.location.client.service.ClientService;
import fr.ecole.location.commun.HorairesAgence;
import fr.ecole.location.contrat.service.ContratService;
import fr.ecole.location.vehicule.service.VehiculeService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;
import org.yaml.snakeyaml.Yaml;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Approche contract-first : openapi.yaml fait référence. Ce test compare les routes
 * déclarées dans le contrat à celles réellement exposées par les contrôleurs.
 * Il ne demande ni base ni Docker (contrôleurs seuls, services mockés).
 */
@WebMvcTest
@Import(ContratOpenApiTest.Horaires.class)
class ContratOpenApiTest {
    private static final Set<String> VERBES = Set.of("get", "post", "put", "patch", "delete");

    @Autowired
    @Qualifier("requestMappingHandlerMapping")
    private RequestMappingHandlerMapping routes;

    @MockitoBean private ClientService clients;
    @MockitoBean private VehiculeService vehicules;
    @MockitoBean private ContratService contrats;

    @Test
    void chaqueRouteDuContratEstExposeeEtAucuneRouteNEstHorsContrat() throws Exception {
        assertThat(routesExposees()).isEqualTo(routesDuContrat());
    }

    private Set<String> routesExposees() {
        Set<String> exposees = new TreeSet<>();
        for (RequestMappingInfo info : routes.getHandlerMethods().keySet()) {
            for (String chemin : info.getPathPatternsCondition().getPatternValues()) {
                if (chemin.startsWith("/api/")) {
                    info.getMethodsCondition().getMethods()
                            .forEach(verbe -> exposees.add(verbe.name() + " " + chemin));
                }
            }
        }
        return exposees;
    }

    @SuppressWarnings("unchecked")
    private static Set<String> routesDuContrat() throws Exception {
        Set<String> declarees = new TreeSet<>();
        try (InputStream contrat = Files.newInputStream(Path.of("openapi.yaml"))) {
            Map<String, Object> racine = new Yaml().load(contrat);
            Map<String, Map<String, Object>> chemins = (Map<String, Map<String, Object>>) racine.get("paths");
            chemins.forEach((chemin, operations) -> operations.keySet().stream()
                    .filter(VERBES::contains)
                    .forEach(verbe -> declarees.add(verbe.toUpperCase() + " " + chemin)));
        }
        return declarees;
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class Horaires {
        @Bean
        HorairesAgence horairesAgence() {
            return new HorairesAgence(Clock.systemUTC(), ZoneOffset.UTC);
        }
    }
}
