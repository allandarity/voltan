package voltan.requests.api;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import voltan.requests.application.UnknownFilmException;
import voltan.requests.domain.FilmDatabaseUnavailableException;
import voltan.requests.domain.NoSuchRequestException;
import voltan.requests.domain.RequestChangedException;
import voltan.requests.domain.RequestDeclinedException;
import voltan.requests.domain.UnrecognisedLinkException;

/** Turns what can go wrong in the domain into answers people can act on. */
@RestControllerAdvice
class ErrorHandler {

    private static final Logger log = LoggerFactory.getLogger(ErrorHandler.class);

    @ExceptionHandler
    ProblemDetail unrecognised(UnrecognisedLinkException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST,
                "That isn't a link to a film on Letterboxd. Paste one like letterboxd.com/film/heat-1995.");
    }

    @ExceptionHandler
    ProblemDetail unknownFilm(UnknownFilmException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "TMDB has no film with that ID.");
    }

    @ExceptionHandler
    ProblemDetail declined(RequestDeclinedException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.getMessage() + ".");
    }

    @ExceptionHandler
    ProblemDetail missing(NoSuchRequestException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, "That request is no longer there.");
    }

    @ExceptionHandler
    ProblemDetail changed(RequestChangedException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
                "Someone else changed this request at the same time. Please try again.");
    }

    @ExceptionHandler
    ProblemDetail filmDatabaseDown(FilmDatabaseUnavailableException e) {
        log.warn("Film lookup failed", e);
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_GATEWAY, "Film search isn't working right now.");
    }
}
