package voltan.watchlist.service;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;
import voltan.common.film.Film;
import voltan.common.film.FilmClient;
import voltan.watchlist.parser.ListedFilm;

/**
 * Works out which film a listed film is. It only accepts a match it can be sure of: a wrong match looks right on
 * screen, while a missing one is shown to its owner to fix.
 */
@Component
class FilmMatcher {

    /** One of two namesakes is clearly meant when it has at least this many votes, and this many times the other's. */
    private static final int WELL_KNOWN_VOTES = 100;
    private static final int CLEAR_LEAD = 20;

    private final FilmClient films;

    FilmMatcher(FilmClient films) {
        this.films = films;
    }

    Optional<Film> match(ListedFilm listed) {
        Integer year = listed.year();
        if (year == null) {
            // Without a year even a famous film may not be the one meant
            List<Film> namesakes = namesakes(listed, null);
            return namesakes.size() == 1 ? Optional.of(namesakes.getFirst()) : Optional.empty();
        }
        List<Film> sameYear = releasedWithin(0, year, namesakes(listed, year));
        if (!sameYear.isEmpty()) {
            return clearlyMeant(sameYear);
        }
        // Festival and general release dates often straddle a new year
        return clearlyMeant(releasedWithin(1, year, namesakes(listed, null)));
    }

    private List<Film> namesakes(ListedFilm listed, Integer year) {
        return films.search(listed.title(), year).stream()
                .filter(film -> FilmTitles.areSame(film.title(), listed.title())
                        || FilmTitles.areSame(film.originalTitle(), listed.title()))
                .toList();
    }

    private static List<Film> releasedWithin(int years, int wanted, List<Film> films) {
        return films.stream().filter(film -> film.year() != null && Math.abs(film.year() - wanted) <= years).toList();
    }

    private static Optional<Film> clearlyMeant(List<Film> candidates) {
        if (candidates.size() < 2) {
            return candidates.stream().findFirst();
        }
        List<Film> ranked = candidates.stream().sorted(Comparator.comparingInt(Film::votes).reversed()).toList();
        Film first = ranked.get(0);
        boolean clear = first.votes() >= WELL_KNOWN_VOTES && first.votes() >= (long) CLEAR_LEAD * ranked.get(1).votes();
        return clear ? Optional.of(first) : Optional.empty();
    }
}
