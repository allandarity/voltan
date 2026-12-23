package voltan.watchlist.infrastructure.tmdb;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import org.jspecify.annotations.Nullable;
import voltan.watchlist.domain.Film;
import voltan.watchlist.domain.FilmDatabase;
import voltan.watchlist.domain.FilmTitle;
import voltan.watchlist.domain.TmdbId;

/** Stands in for TMDB until a token is configured. Knows the films in samples/watchlist.csv. */
class SampleFilmDatabase implements FilmDatabase {

    private static final List<Film> FILMS = List.of(
            film(438631, "Dune", 2021),
            film(841, "Dune", 1984),
            film(278, "The Shawshank Redemption", 1994),
            film(496243, "Parasite", 2019),
            film(1091, "The Thing", 1982),
            film(60935, "The Thing", 2011),
            film(78, "Blade Runner", 1982),
            film(335984, "Blade Runner 2049", 2017),
            film(348, "Alien", 1979),
            film(1398, "Stalker", 1979),
            film(949, "Heat", 1995),
            film(329865, "Arrival", 2016));

    private static Film film(int id, String title, int year) {
        return new Film(new TmdbId(id), new FilmTitle(title), null, year, null, 0);
    }

    @Override
    public List<Film> search(String title, @Nullable Integer year) {
        String wanted = title.strip().toLowerCase(Locale.ROOT);
        return FILMS.stream()
                .filter(film -> film.title().value().toLowerCase(Locale.ROOT).contains(wanted))
                .filter(film -> year == null || year.equals(film.year()))
                .toList();
    }

    @Override
    public Optional<Film> find(TmdbId id) {
        return FILMS.stream().filter(film -> film.id().equals(id)).findFirst();
    }
}
