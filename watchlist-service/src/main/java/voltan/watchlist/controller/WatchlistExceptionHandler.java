package voltan.watchlist.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import voltan.common.data.ConcurrentChangeException;
import voltan.watchlist.parser.UnreadableWatchlistException;
import voltan.watchlist.service.ItemNotOnWatchlistException;

/** Turns what can go wrong into answers people can act on. */
@RestControllerAdvice
class WatchlistExceptionHandler {

    @ExceptionHandler
    ProblemDetail unreadable(UnreadableWatchlistException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
    }

    @ExceptionHandler
    ProblemDetail notOnWatchlist(ItemNotOnWatchlistException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, "That film is not on your watchlist.");
    }

    @ExceptionHandler
    ProblemDetail changed(ConcurrentChangeException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
                "Your watchlist was changed at the same time. Please try again.");
    }
}
