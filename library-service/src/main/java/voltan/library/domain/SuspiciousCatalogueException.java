package voltan.library.domain;

public class SuspiciousCatalogueException extends RuntimeException {
    public SuspiciousCatalogueException(String source) {
        super("The catalogue from " + source + " came back empty, keeping the previous copy");
    }
}
