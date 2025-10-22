package com.example.poc;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

  @Bean
  public OpenAPI vertexAiOpenApi() {
    return new OpenAPI()
        .info(new Info()
            .title("Vertex AI Spring Boot POC")
            .description("Simple proxy exposing Gemini chat endpoint.")
            .version("v1"));
  }
}
