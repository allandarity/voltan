package voltan.library.client;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
class MediaServerConfig {

    @Bean
    MediaServerClient mediaServerClient(RestClient.Builder builder, JellyfinProperties jellyfin) {
        return jellyfin.isConfigured() ? new JellyfinClient(builder, jellyfin) : new SampleMediaServerClient();
    }
}
