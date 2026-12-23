package voltan.library.domain;

public class MediaServerUnavailableException extends RuntimeException {
    public MediaServerUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
