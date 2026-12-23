package voltan.library.domain;

import java.util.List;

/** Everything a media server held at one moment. */
public record CatalogueSnapshot(String source, List<Movie> movies) {
    public CatalogueSnapshot {
        movies = List.copyOf(movies);
    }
}
