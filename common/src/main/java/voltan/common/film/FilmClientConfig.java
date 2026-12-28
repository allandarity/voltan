package voltan.common.film;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.web.client.RestClient;

/** Import this to look films up. */
@Configuration
@EnableConfigurationProperties(TmdbProperties.class)
@Import(FilmExceptionHandler.class)
public class FilmClientConfig {

    @Bean
    FilmClient filmClient(RestClient.Builder builder, TmdbProperties tmdb) {
        return tmdb.isConfigured() ? new TmdbClient(builder, tmdb) : new SampleFilmClient();
    }
}
