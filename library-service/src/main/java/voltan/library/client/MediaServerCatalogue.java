package voltan.library.client;

import java.util.List;
import voltan.library.entity.Movie;

/** Everything a media server had at one moment. */
public record MediaServerCatalogue(String source, List<Movie> movies) {
}
