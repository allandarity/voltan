package voltan.common.film;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
class FilmExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(FilmExceptionHandler.class);

    @ExceptionHandler
    ProblemDetail unknownFilm(UnknownFilmException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "TMDB has no film with that ID.");
    }

    @ExceptionHandler
    ProblemDetail unavailable(FilmClientException e) {
        log.warn("Film search failed", e);
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_GATEWAY, "Film search isn't working right now.");
    }
}
