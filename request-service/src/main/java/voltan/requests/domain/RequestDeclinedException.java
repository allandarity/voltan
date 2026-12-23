package voltan.requests.domain;

public class RequestDeclinedException extends RuntimeException {
    public RequestDeclinedException(Film film) {
        super(film.title() + " was asked for before and declined");
    }
}
