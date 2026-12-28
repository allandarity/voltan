package voltan.watchlist;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.context.annotation.Import;
import voltan.common.film.FilmClientConfig;
import voltan.common.library.LibraryClientConfig;
import voltan.common.security.ResourceServerConfig;

@SpringBootApplication
@ConfigurationPropertiesScan
@Import({ResourceServerConfig.class, FilmClientConfig.class, LibraryClientConfig.class})
public class WatchlistApplication {
    public static void main(String[] args) {
        SpringApplication.run(WatchlistApplication.class, args);
    }
}
