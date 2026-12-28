package voltan.common.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

class CurrentUserTest {

    private static CurrentUser signedInWith(Map<String, Object> claims, String... authorities) {
        var token = Jwt.withTokenValue("token").header("alg", "none").subject("1").claims(all -> all.putAll(claims)).build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(
                token, List.of(authorities).stream().map(SimpleGrantedAuthority::new).toList()));
        return CurrentUser.get();
    }

    @AfterEach
    void signOut() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void usesTheBestNameThereIs() {
        assertThat(signedInWith(Map.of("name", "Sam", "preferred_username", "sam1")).name()).isEqualTo("Sam");
        assertThat(signedInWith(Map.of("name", " ", "preferred_username", "sam1")).name()).isEqualTo("sam1");
        assertThat(signedInWith(Map.of()).name()).isEqualTo("Someone");
    }

    @Test
    void knowsAdmins() {
        assertThat(signedInWith(Map.of(), "ROLE_admin").admin()).isTrue();
        assertThat(signedInWith(Map.of(), "ROLE_user").admin()).isFalse();
    }

    @Test
    void thereIsNobodyWithoutAToken() {
        assertThatThrownBy(CurrentUser::get).isInstanceOf(IllegalStateException.class);
    }
}
