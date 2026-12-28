package voltan.gateway;

import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.web.bind.annotation.RestController;
import voltan.gateway.api.MeApi;
import voltan.gateway.dto.CurrentUserResponse;

@RestController
class MeController implements MeApi {

    @Override
    public ResponseEntity<CurrentUserResponse> getMe() {
        var user = (OidcUser) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        List<String> roles = user.getClaimAsStringList("roles");
        String name = user.getFullName() != null ? user.getFullName() : user.getPreferredUsername();
        boolean admin = roles != null && roles.contains("admin");
        return ResponseEntity.ok(new CurrentUserResponse(user.getPreferredUsername(), name, admin));
    }
}
