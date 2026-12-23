package voltan.watchlist.api;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import voltan.watchlist.application.UnknownFilmException;
import voltan.watchlist.application.UnreadableWatchlistException;
import voltan.watchlist.domain.FilmDatabaseUnavailableException;
import voltan.watchlist.domain.ItemNotOnWatchlistException;
import voltan.watchlist.domain.WatchlistChangedException;

/** Turns what can go wrong in the domain into answers people can act on. */
@RestControllerAdvice
class ErrorHandler {

    private static final Logger log = LoggerFactory.getLogger(ErrorHandler.class);

    @ExceptionHandler
    ProblemDetail unreadable(UnreadableWatchlistException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
    }

    @ExceptionHandler
    ProblemDetail unknownFilm(UnknownFilmException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "TMDB has no film with that ID.");
    }

    @ExceptionHandler
    ProblemDetail notOnWatchlist(ItemNotOnWatchlistException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, "That film is not on your watchlist.");
    }

    @ExceptionHandler
    ProblemDetail changed(WatchlistChangedException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
                "Your watchlist was changed at the same time. Please try again.");
    }

    @ExceptionHandler
    ProblemDetail filmDatabaseDown(FilmDatabaseUnavailableException e) {
        log.warn("Film search failed", e);
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_GATEWAY, "Film search isn't working right now.");
    }
}
