package voltan.common.library;

public class LibraryUnavailableException extends RuntimeException {
    public LibraryUnavailableException(Throwable cause) {
        super("The library could not be asked: " + cause.getMessage(), cause);
    }
}
