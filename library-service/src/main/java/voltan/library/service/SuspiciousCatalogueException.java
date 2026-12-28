package voltan.library.service;

public class SuspiciousCatalogueException extends RuntimeException {
    SuspiciousCatalogueException(String source) {
        super("The catalogue from " + source + " came back empty, keeping the previous copy");
    }
}
