package voltan.library.api;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import voltan.library.domain.MediaServerUnavailableException;
import voltan.library.domain.SuspiciousCatalogueException;

/** The details are shown to people, so they say nothing about addresses or keys. */
@RestControllerAdvice
class ErrorHandler {

    private static final Logger log = LoggerFactory.getLogger(ErrorHandler.class);

    @ExceptionHandler
    ProblemDetail unavailable(MediaServerUnavailableException e) {
        log.warn("Sync failed", e);
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_GATEWAY, "Jellyfin can't be reached right now.");
    }

    @ExceptionHandler
    ProblemDetail suspicious(SuspiciousCatalogueException e) {
        log.warn(e.getMessage());
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_GATEWAY,
                "Jellyfin says it has no films, so the previous list was kept.");
    }
}
