package fr.ecole.location.config;

import java.util.List;

import fr.ecole.location.commun.web.Erreur;
import io.swagger.v3.core.converter.ModelConverters;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;

@Configuration
class ConfigurationOpenApi {
    @Bean
    OpenAPI documentation() {
        Components composants = new Components();
        ModelConverters.getInstance().read(Erreur.class).forEach(composants::addSchemas);
        for (HttpStatus statut : List.of(HttpStatus.BAD_REQUEST, HttpStatus.NOT_FOUND, HttpStatus.CONFLICT)) {
            composants.addResponses("Erreur" + statut.value(), new ApiResponse()
                    .description(statut.getReasonPhrase())
                    .content(new Content().addMediaType("application/json", new MediaType()
                            .schema(new Schema<>().$ref("#/components/schemas/Erreur")))));
        }
        return new OpenAPI().info(new Info().title("Location Auto").version("1.0.0"))
                .security(List.of()).servers(List.of(new Server().url("/"))).components(composants);
    }
}
