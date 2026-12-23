package voltan.library.infrastructure.mediaserver;

import java.util.List;
import org.jspecify.annotations.Nullable;
import voltan.library.domain.CatalogueSnapshot;
import voltan.library.domain.MediaServer;
import voltan.library.domain.Movie;
import voltan.library.domain.MovieId;
import voltan.library.domain.TmdbId;

/** Stands in for Jellyfin until a server is configured. The app shows a notice when the source is "sample". */
class SampleMediaServer implements MediaServer {

    @Override
    public CatalogueSnapshot takeSnapshot() {
        return new CatalogueSnapshot("sample", List.of(
                movie(1, "Dune", 2021, new TmdbId(438631)),
                movie(2, "The Shawshank Redemption", 1994, new TmdbId(278)),
                movie(3, "Parasite", 2019, new TmdbId(496243)),
                movie(4, "The Thing", 1982, new TmdbId(1091)),
                movie(5, "Blade Runner", 1982, new TmdbId(78)),
                movie(6, "Alien", 1979, new TmdbId(348)),
                movie(7, "Home Video 2009", 2009, null)));
    }

    private static Movie movie(int number, String title, int year, @Nullable TmdbId tmdbId) {
        return new Movie(new MovieId("sample-" + number), title, year, tmdbId, null);
    }
}
