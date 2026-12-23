package voltan.gateway;

import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
class MeController {

    record Me(String username, String name, boolean admin) {
    }

    @GetMapping("/api/me")
    Me me(@AuthenticationPrincipal OidcUser user) {
        List<String> roles = user.getClaimAsStringList("roles");
        String name = user.getFullName() != null ? user.getFullName() : user.getPreferredUsername();
        return new Me(user.getPreferredUsername(), name, roles != null && roles.contains("admin"));
    }
}
