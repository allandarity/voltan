package voltan.library.infrastructure.mediaserver;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties("voltan.jellyfin")
record JellyfinProperties(@DefaultValue("") String url, @DefaultValue("") String apiKey) {

    boolean isConfigured() {
        return !url.isBlank();
    }
}
