package voltan.watchlist.infrastructure.tmdb;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;
import voltan.watchlist.domain.FilmDatabase;
import voltan.watchlist.domain.FilmMatcher;

@Configuration
class FilmDatabaseConfig {

    @Bean
    FilmDatabase filmDatabase(RestClient.Builder builder, TmdbProperties tmdb) {
        return tmdb.isConfigured() ? new TmdbFilmDatabase(builder, tmdb) : new SampleFilmDatabase();
    }

    @Bean
    FilmMatcher filmMatcher(FilmDatabase films) {
        return new FilmMatcher(films);
    }
}
