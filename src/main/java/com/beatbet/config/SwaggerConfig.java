package com.beatbet.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * Swagger / OpenAPI configuration.
 * Access docs at: http://localhost:8080/swagger-ui.html
 */
@Configuration
public class SwaggerConfig {

    @Bean
    public OpenAPI beatBetOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("BeatBet - Music Hit Prediction API")
                        .description(
                                "🎵 Predicts whether a song will be a **HIT** or **FLOP** " +
                                "using a Linear Regression model trained on Spotify data via Weka.\n\n" +
                                "**ML Pipeline:** Load CSV → Normalize Features → Train Linear Regression → Save Model\n\n" +
                                "**Interview One-liner:** *I trained a Linear Regression model on Spotify dataset " +
                                "using Weka in Java to predict song hit probability.*"
                        )
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("BeatBet Team")
                                .email("dev@beatbet.com")
                                .url("https://github.com/beatbet"))
                        .license(new License().name("MIT").url("https://opensource.org/licenses/MIT")))
                .servers(List.of(
                        new Server().url("http://localhost:8080").description("Local Development")
                ));
    }
}
