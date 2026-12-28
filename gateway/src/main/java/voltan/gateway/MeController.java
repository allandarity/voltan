package voltan.gateway;

import java.util.List;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.web.bind.annotation.RestController;
import voltan.gateway.api.MeApi;
import voltan.gateway.dto.MeResponse;

@RestController
class MeController implements MeApi {

    @Override
    public MeResponse getMe() {
        var user = (OidcUser) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        List<String> roles = user.getClaimAsStringList("roles");
        String name = user.getFullName() != null ? user.getFullName() : user.getPreferredUsername();
        return new MeResponse(user.getPreferredUsername(), name, roles != null && roles.contains("admin"));
    }
}
