package voltan.library.domain;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/** Our own copy of what the media server holds, so we can answer while it is down. */
public interface Catalogue {

    List<Movie> movies();

    Set<TmdbId> heldAmong(Collection<TmdbId> wanted);

    Optional<CatalogueSync> lastSync();

    /** Takes effect all at once: nobody sees a half-filled catalogue. */
    CatalogueSync replaceWith(CatalogueSnapshot snapshot);
}
