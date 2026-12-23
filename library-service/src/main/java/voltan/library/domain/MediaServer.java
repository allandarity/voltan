package voltan.library.domain;

/** Where the films really live. */
public interface MediaServer {

    /** @throws MediaServerUnavailableException when it cannot be read */
    CatalogueSnapshot takeSnapshot();
}
