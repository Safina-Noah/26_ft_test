package team.ft.reponote.common.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.servers.Server;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {
  @Bean
  OpenAPI openAPI() {
    // Keep session cookies and CSRF on the frontend origin behind Vite/Vercel rewrites.
    return new OpenAPI().servers(List.of(new Server().url("/")));
  }
}
