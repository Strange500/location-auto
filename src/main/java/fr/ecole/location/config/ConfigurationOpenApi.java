package fr.ecole.location.config;

import java.util.List;

import fr.ecole.location.commun.web.Erreur;
import io.swagger.v3.core.converter.ModelConverters;
import io.swagger.v3.core.jackson.ModelResolver;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.servers.Server;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;

/**
 * Réglages de la spécification générée par springdoc. Toute la documentation OpenAPI
 * reste dans la couche interface : le modèle métier ne porte aucune annotation swagger.
 */
@Configuration
class ConfigurationOpenApi {
    static {
        // Les énumérations deviennent des schémas nommés (StatutContrat, EtatVehicule, MotifAnnulation)
        // sans annoter les classes du modèle métier. Le front en tire ses types.
        ModelResolver.enumsAsRef = true;
    }

    @Bean
    OpenAPI documentation() {
        Components composants = new Components();
        for (HttpStatus statut : List.of(HttpStatus.BAD_REQUEST, HttpStatus.NOT_FOUND, HttpStatus.CONFLICT)) {
            composants.addResponses("Erreur" + statut.value(), new ApiResponse()
                    .description(statut.getReasonPhrase())
                    .content(new Content().addMediaType("application/json", new MediaType()
                            .schema(new Schema<>().$ref("#/components/schemas/Erreur")))));
        }
        return new OpenAPI().info(new Info().title("Location Auto").version("1.0.0"))
                .security(List.of()).servers(List.of(new Server().url("/"))).components(composants);
    }

    /**
     * Ajoute le schéma {@code Erreur} après la copie du bean {@link #documentation()} par springdoc.
     * Placé dans le bean, son champ {@code champs} (une Map) faisait échouer cette copie JSON
     * (« additionalProperties must be either a Boolean or a Schema instance »).
     */
    @Bean
    OpenApiCustomizer schemaErreur() {
        return openApi -> ModelConverters.getInstance().read(Erreur.class)
                .forEach(openApi.getComponents()::addSchemas);
    }
}
