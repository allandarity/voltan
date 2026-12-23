package voltan.gateway;

import static org.springframework.cloud.gateway.server.mvc.filter.BeforeFilterFunctions.preserveHostHeader;
import static org.springframework.cloud.gateway.server.mvc.filter.BeforeFilterFunctions.uri;
import static org.springframework.cloud.gateway.server.mvc.filter.TokenRelayFilterFunctions.tokenRelay;
import static org.springframework.cloud.gateway.server.mvc.handler.GatewayRouterFunctions.route;
import static org.springframework.cloud.gateway.server.mvc.handler.HandlerFunctions.http;
import static org.springframework.cloud.gateway.server.mvc.predicate.GatewayRequestPredicates.path;

import java.net.URI;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.client.ClientAuthorizationException;
import org.springframework.security.oauth2.core.OAuth2ErrorCodes;
import org.springframework.web.servlet.function.HandlerFilterFunction;
import org.springframework.web.servlet.function.RouterFunction;
import org.springframework.web.servlet.function.ServerResponse;

@Configuration
class Routes {

    private static final Logger log = LoggerFactory.getLogger(Routes.class);

    @Bean
    @Order(1)
    RouterFunction<ServerResponse> library(GatewayProperties properties) {
        return route("library")
                .route(path("/api/library/**"), http())
                .before(uri(properties.libraryUrl()))
                .filter(userToken())
                .build();
    }

    @Bean
    @Order(2)
    RouterFunction<ServerResponse> watchlist(GatewayProperties properties) {
        return route("watchlist")
                .route(path("/api/watchlist/**"), http())
                .before(uri(properties.watchlistUrl()))
                .filter(userToken())
                .build();
    }

    @Bean
    @Order(3)
    RouterFunction<ServerResponse> requests(GatewayProperties properties) {
        return route("requests")
                .route(path("/api/requests/**"), http())
                .before(uri(properties.requestsUrl()))
                .filter(userToken())
                .build();
    }

    /**
     * Only what the login pages need. Keycloak's admin console is deliberately not reachable from here.
     *
     * <p>Keycloak has to see the address the browser used. If it sees localhost it marks its cookies as HTTPS-only,
     * and browsers on the home network then drop them, which breaks login.
     */
    @Bean
    @Order(4)
    RouterFunction<ServerResponse> keycloak(GatewayProperties properties) {
        return route("keycloak")
                .route(path("/auth/realms/voltan/**").or(path("/auth/resources/**")), http())
                .before(uri(origin(properties.keycloakUrl())))
                .before(preserveHostHeader())
                .build();
    }

    /** Everything that is not an API, a login page or the gateway's own error response is the React app. */
    @Bean
    @Order(100)
    RouterFunction<ServerResponse> web(GatewayProperties properties) {
        return route("web")
                .route(path("/api/**").or(path("/auth/**")).or(path("/error")).negate(), http())
                .before(uri(properties.webUrl()))
                .build();
    }

    /** Adds the user's access token, refreshing it when needed. */
    private static HandlerFilterFunction<ServerResponse, ServerResponse> userToken() {
        HandlerFilterFunction<ServerResponse, ServerResponse> handleFailure = (request, next) -> {
            try {
                return next.handle(request);
            } catch (ClientAuthorizationException e) {
                if (!OAuth2ErrorCodes.INVALID_GRANT.equals(e.getError().getErrorCode())) {
                    log.warn("Could not refresh a token: {}", e.getMessage());
                    return ServerResponse.status(HttpStatus.SERVICE_UNAVAILABLE).build();
                }
                // Keycloak has ended the login, so end ours too and let the app send them to sign in
                request.servletRequest().getSession().invalidate();
                return ServerResponse.status(HttpStatus.UNAUTHORIZED).build();
            }
        };
        return handleFailure.andThen(tokenRelay());
    }

    private static String origin(String url) {
        return URI.create(url).resolve("/").toString();
    }
}
