package voltan.requests.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import voltan.common.data.ConcurrentChangeException;
import voltan.requests.service.RequestDeclinedException;
import voltan.requests.service.RequestNotFoundException;
import voltan.requests.service.UnrecognisedLinkException;

/** Turns what can go wrong into answers people can act on. */
@RestControllerAdvice
class RequestExceptionHandler {

    @ExceptionHandler
    ProblemDetail unrecognised(UnrecognisedLinkException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST,
                "That isn't a link to a film on Letterboxd. Paste one like letterboxd.com/film/heat-1995.");
    }

    @ExceptionHandler
    ProblemDetail declined(RequestDeclinedException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.getMessage() + ".");
    }

    @ExceptionHandler
    ProblemDetail notFound(RequestNotFoundException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, "That request is no longer there.");
    }

    @ExceptionHandler
    ProblemDetail changed(ConcurrentChangeException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
                "Someone else changed this request at the same time. Please try again.");
    }
}
