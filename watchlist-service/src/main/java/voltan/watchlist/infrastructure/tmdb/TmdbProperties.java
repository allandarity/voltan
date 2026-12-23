package voltan.watchlist.infrastructure.tmdb;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/** @param token the "API Read Access Token", not the shorter API key */
@ConfigurationProperties("voltan.tmdb")
record TmdbProperties(String url, @DefaultValue("") String token) {

    boolean isConfigured() {
        return !token.isBlank();
    }
}
