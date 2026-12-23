package voltan.requests.domain;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface RequestQueue {

    Optional<FilmRequest> find(TmdbId film);

    List<FilmRequest> findAll(Collection<TmdbId> films);

    List<FilmRequest> all();

    /** @throws RequestChangedException when it was saved by someone else since it was loaded */
    void save(FilmRequest request);

    /** @throws RequestChangedException when it was saved by someone else since it was loaded */
    void remove(FilmRequest request);
}
