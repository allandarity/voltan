package voltan.watchlist.domain;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Works out which film a listed film is. It only accepts a match it can be sure of: a wrong match looks right on
 * screen, while a missing one is shown to its owner to fix.
 */
public class FilmMatcher {

    /** One of two namesakes is clearly meant when it has at least this many votes, and this many times the other's. */
    private static final int WELL_KNOWN_VOTES = 100;
    private static final int CLEAR_LEAD = 20;

    private final FilmDatabase films;

    public FilmMatcher(FilmDatabase films) {
        this.films = films;
    }

    public Optional<Film> match(ListedFilm listed) {
        String title = listed.title().value();
        Integer year = listed.year();
        if (year == null) {
            // Without a year even a famous film may not be the one meant
            List<Film> namesakes = calledTheSame(films.search(title, null), listed);
            return namesakes.size() == 1 ? Optional.of(namesakes.getFirst()) : Optional.empty();
        }
        List<Film> sameYear = calledTheSame(films.search(title, year), listed).stream()
                .filter(film -> film.isFrom(year, 0)).toList();
        if (!sameYear.isEmpty()) {
            return clearlyMeant(sameYear);
        }
        // Festival and general release dates often straddle a new year
        return clearlyMeant(calledTheSame(films.search(title, null), listed).stream()
                .filter(film -> film.isFrom(year, 1)).toList());
    }

    private static List<Film> calledTheSame(List<Film> films, ListedFilm listed) {
        return films.stream().filter(film -> film.isCalled(listed.title())).toList();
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
