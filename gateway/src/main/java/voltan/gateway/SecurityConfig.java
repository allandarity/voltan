package voltan.gateway;

import jakarta.servlet.DispatcherType;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.CsrfConfigurer;
import org.springframework.security.oauth2.client.oidc.web.logout.OidcClientInitiatedLogoutSuccessHandler;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.registration.InMemoryClientRegistrationRepository;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.logout.LogoutSuccessHandler;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;

@Configuration
class SecurityConfig {

    private static final Logger log = LoggerFactory.getLogger(SecurityConfig.class);

    @Bean
    SecurityFilterChain security(HttpSecurity http, LogoutSuccessHandler logoutSuccessHandler) throws Exception {
        var api = PathPatternRequestMatcher.withDefaults().matcher("/api/**");
        return http
                .authorizeHttpRequests(auth -> auth
                        // Otherwise a failure while signed out is reported as "please sign in"
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers("/auth/**", "/actuator/health/**").permitAll()
                        .anyRequest().authenticated())
                .oauth2Login(login -> login
                        .loginPage("/oauth2/authorization/keycloak")
                        .failureHandler(loginFailed()))
                // The app wants a 401 it can react to, not a redirect to an HTML login page
                .exceptionHandling(errors -> errors
                        .defaultAuthenticationEntryPointFor(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED), api))
                // Keycloak protects its own forms
                .csrf(CsrfConfigurer::spa)
                .csrf(csrf -> csrf.ignoringRequestMatchers("/auth/**"))
                .logout(logout -> logout.logoutSuccessHandler(logoutSuccessHandler))
                .build();
    }

    /** A page rather than a redirect: Keycloak would sign the person straight back in and loop. */
    private static AuthenticationFailureHandler loginFailed() {
        return (request, response, exception) -> {
            log.warn("Login failed: {}", exception.getMessage());
            response.setStatus(HttpStatus.UNAUTHORIZED.value());
            response.setContentType("text/html;charset=UTF-8");
            response.getWriter().write("""
                    <!doctype html><html lang="en"><title>Sign-in failed</title>
                    <h1>Sign-in didn't complete</h1><p><a href="/">Try again</a></p></html>
                    """);
        };
    }

    /**
     * The endpoints are listed rather than discovered so the gateway can start before Keycloak, and because
     * browsers and the gateway reach Keycloak at different addresses.
     */
    @Bean
    ClientRegistrationRepository clientRegistrations(GatewayProperties properties) {
        String browser = properties.publicUrl() + "/auth/realms/voltan";
        String internal = properties.keycloakUrl() + "/realms/voltan/protocol/openid-connect";
        return new InMemoryClientRegistrationRepository(ClientRegistration.withRegistrationId("keycloak")
                .clientId("voltan-gateway")
                .clientSecret(properties.clientSecret())
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .clientSettings(ClientRegistration.ClientSettings.builder().requireProofKey(true).build())
                .redirectUri(properties.publicUrl() + "/login/oauth2/code/keycloak")
                .scope("openid", "profile", "email")
                .issuerUri(browser)
                .authorizationUri(browser + "/protocol/openid-connect/auth")
                .tokenUri(internal + "/token")
                .jwkSetUri(internal + "/certs")
                .userNameAttributeName("preferred_username")
                .providerConfigurationMetadata(
                        Map.of("end_session_endpoint", browser + "/protocol/openid-connect/logout"))
                .build());
    }

    /** Logout is called with fetch, so hand back the Keycloak logout address for the page to navigate to. */
    @Bean
    LogoutSuccessHandler logoutSuccessHandler(ClientRegistrationRepository clients, GatewayProperties properties) {
        var handler = new OidcClientInitiatedLogoutSuccessHandler(clients);
        handler.setPostLogoutRedirectUri(properties.publicUrl() + "/");
        handler.setRedirectStrategy((request, response, url) -> {
            response.setContentType(MediaType.TEXT_PLAIN_VALUE);
            response.getWriter().write(url);
        });
        return handler;
    }
}
