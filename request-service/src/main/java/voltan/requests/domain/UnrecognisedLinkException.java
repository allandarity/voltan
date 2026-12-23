package voltan.requests.domain;

public class UnrecognisedLinkException extends RuntimeException {
    public UnrecognisedLinkException() {
        super("Not a link to a film on Letterboxd");
    }
}
