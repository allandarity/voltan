package voltan.library.client;

import java.util.List;
import org.jspecify.annotations.Nullable;
import voltan.library.entity.Movie;

/** Stands in for Jellyfin until a server is configured. The app shows a notice when the source is "sample". */
class SampleMediaServerClient implements MediaServerClient {

    @Override
    public MediaServerCatalogue fetchCatalogue() {
        return new MediaServerCatalogue("sample", List.of(
                movie(1, "Dune", 2021, 438631),
                movie(2, "The Shawshank Redemption", 1994, 278),
                movie(3, "Parasite", 2019, 496243),
                movie(4, "The Thing", 1982, 1091),
                movie(5, "Blade Runner", 1982, 78),
                movie(6, "Alien", 1979, 348),
                movie(7, "Home Video 2009", 2009, null)));
    }

    private static Movie movie(int number, String title, int year, @Nullable Integer tmdbId) {
        return new Movie("sample-" + number, title, year, tmdbId, null);
    }
}
