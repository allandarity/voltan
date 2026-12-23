package voltan.library.infrastructure.mediaserver;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;
import voltan.library.domain.MediaServer;

@Configuration
class MediaServerConfig {

    @Bean
    MediaServer mediaServer(RestClient.Builder builder, JellyfinProperties jellyfin) {
        return jellyfin.isConfigured() ? new JellyfinMediaServer(builder, jellyfin) : new SampleMediaServer();
    }
}
