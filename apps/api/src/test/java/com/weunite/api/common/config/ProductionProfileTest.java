package com.weunite.api.common.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ProductionProfileTest {

  private static Properties prod() throws IOException {
    Properties properties = new Properties();
    try (InputStream in =
        ProductionProfileTest.class.getResourceAsStream("/application-prod.properties")) {
      assertThat(in).as("application-prod.properties on the classpath").isNotNull();
      properties.load(in);
    }
    return properties;
  }

  @Test
  @DisplayName("Prod profile should not log SQL or baseline an unknown schema")
  void disablesDevOnlyPersistenceSettings() throws IOException {
    Properties properties = prod();
    assertThat(properties.getProperty("spring.jpa.show-sql")).isEqualTo("false");
    assertThat(properties.getProperty("spring.flyway.baseline-on-migrate")).isEqualTo("false");
  }

  @Test
  @DisplayName("Prod profile should require origins and DB settings with no localhost fallback")
  void requiresEnvironmentWithoutLocalDefaults() throws IOException {
    Properties properties = prod();
    assertThat(properties.getProperty("app.cors.allowed-origins"))
        .isEqualTo("${CORS_ALLOWED_ORIGINS}");
    assertThat(properties.getProperty("spring.datasource.url")).doesNotContain("localhost");
    assertThat(properties.getProperty("spring.datasource.password")).isEqualTo("${DB_PASSWORD}");
  }

  @Test
  @DisplayName("Prod profile should expose only the health endpoint and hide API docs")
  void locksDownOperationalEndpoints() throws IOException {
    Properties properties = prod();
    assertThat(properties.getProperty("management.endpoints.web.exposure.include"))
        .isEqualTo("health");
    assertThat(properties.getProperty("springdoc.swagger-ui.enabled")).isEqualTo("false");
    assertThat(properties.getProperty("server.error.include-stacktrace")).isEqualTo("never");
  }
}
