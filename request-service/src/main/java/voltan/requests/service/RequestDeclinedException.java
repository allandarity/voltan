package voltan.requests.service;

public class RequestDeclinedException extends RuntimeException {
    RequestDeclinedException(String title) {
        super(title + " was asked for before and declined");
    }
}
