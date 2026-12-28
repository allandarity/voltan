package voltan.library.service;

public class SuspiciousCatalogueException extends RuntimeException {
    SuspiciousCatalogueException(String source, int before, int now) {
        super("The catalogue from %s went from %d films to %s, keeping the previous copy"
                .formatted(source, before, now == 0 ? "empty" : now));
    }
}
