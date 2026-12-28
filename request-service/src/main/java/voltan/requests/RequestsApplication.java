package voltan.requests;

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
public class RequestsApplication {
    public static void main(String[] args) {
        SpringApplication.run(RequestsApplication.class, args);
    }
}
