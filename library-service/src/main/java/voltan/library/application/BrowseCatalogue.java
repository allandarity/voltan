package voltan.library.application;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.springframework.stereotype.Service;
import voltan.library.domain.Catalogue;
import voltan.library.domain.CatalogueSync;
import voltan.library.domain.Movie;
import voltan.library.domain.TmdbId;

@Service
public class BrowseCatalogue {

    private final Catalogue catalogue;

    public BrowseCatalogue(Catalogue catalogue) {
        this.catalogue = catalogue;
    }

    public List<Movie> movies() {
        return catalogue.movies();
    }

    public Set<TmdbId> availableAmong(Collection<TmdbId> wanted) {
        return catalogue.heldAmong(wanted);
    }

    public Optional<CatalogueSync> lastSync() {
        return catalogue.lastSync();
    }
}
