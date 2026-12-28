package voltan.gateway;

import java.util.Map;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * @param publicUrl   the address people use in their browser, without a trailing slash
 * @param keycloakUrl how the gateway itself reaches Keycloak, including its /auth path
 * @param services    the APIs behind the gateway, which get the access token of the signed-in person
 */
@ConfigurationProperties("voltan")
public record GatewayProperties(
        String publicUrl,
        String keycloakUrl,
        String clientSecret,
        String webUrl,
        Map<String, Service> services) {

    /** @param path what the service answers, such as /api/library/** */
    public record Service(String path, String url) {
    }
}
