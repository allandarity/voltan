package voltan.library.client;

/** Where the films really live. For another kind of server, add an implementation and choose it in MediaServerConfig. */
public interface MediaServerClient {

    /** @throws MediaServerUnavailableException when it cannot be read */
    MediaServerCatalogue fetchCatalogue();
}
