package voltan.common.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

/**
 * The person a call is made for. Controllers read it here, because the methods generated from the API contracts only
 * have the parameters that are part of the API.
 *
 * @param name how to show them to others
 */
public record CurrentUser(String id, String name, boolean admin) {

    public static CurrentUser get() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (!(authentication instanceof JwtAuthenticationToken user)) {
            throw new IllegalStateException("Only for calls made with an access token");
        }
        Jwt token = user.getToken();
        String name = token.getClaimAsString("name");
        if (name == null || name.isBlank()) {
            name = token.getClaimAsString("preferred_username");
        }
        boolean admin = user.getAuthorities().stream().anyMatch(it -> "ROLE_admin".equals(it.getAuthority()));
        return new CurrentUser(token.getSubject(), name == null ? "Someone" : name, admin);
    }
}
