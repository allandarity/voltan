package voltan.common.film;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/** @param token the "API Read Access Token", not the shorter API key. Without one, sample films are used */
@ConfigurationProperties("voltan.tmdb")
record TmdbProperties(@DefaultValue("https://api.themoviedb.org/3") String url, @DefaultValue("") String token) {

    boolean isConfigured() {
        return !token.isBlank();
    }
}
