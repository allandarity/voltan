package voltan.gateway;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * @param publicUrl   the address people use in their browser, without a trailing slash
 * @param keycloakUrl how the gateway itself reaches Keycloak, including its /auth path
 */
@ConfigurationProperties("voltan")
public record GatewayProperties(
        String publicUrl,
        String keycloakUrl,
        String clientSecret,
        String libraryUrl,
        String watchlistUrl,
        String requestsUrl,
        String webUrl) {
}
