package voltan.requests.domain;

public class RequestChangedException extends RuntimeException {
    public RequestChangedException(Throwable cause) {
        super("The request was changed at the same time", cause);
    }
}
