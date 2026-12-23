package voltan.requests.infrastructure.persistence;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.relational.core.conversion.DbActionExecutionException;
import org.springframework.stereotype.Repository;
import voltan.requests.domain.Film;
import voltan.requests.domain.FilmRequest;
import voltan.requests.domain.Person;
import voltan.requests.domain.RequestChangedException;
import voltan.requests.domain.RequestQueue;
import voltan.requests.domain.Supporter;
import voltan.requests.domain.TmdbId;

@Repository
class JdbcRequestQueue implements RequestQueue {

    private final FilmRequestRows rows;

    JdbcRequestQueue(FilmRequestRows rows) {
        this.rows = rows;
    }

    @Override
    public Optional<FilmRequest> find(TmdbId film) {
        return rows.findById(film.value()).map(JdbcRequestQueue::toDomain);
    }

    @Override
    public List<FilmRequest> findAll(Collection<TmdbId> films) {
        return rows.findAllById(films.stream().map(TmdbId::value).toList()).stream()
                .map(JdbcRequestQueue::toDomain).toList();
    }

    @Override
    public List<FilmRequest> all() {
        return rows.findAll().stream().map(JdbcRequestQueue::toDomain).toList();
    }

    @Override
    public void save(FilmRequest request) {
        detectingChanges(() -> rows.save(toRow(request)));
    }

    @Override
    public void remove(FilmRequest request) {
        detectingChanges(() -> rows.delete(toRow(request)));
    }

    private static void detectingChanges(Runnable write) {
        try {
            write.run();
        } catch (OptimisticLockingFailureException | DuplicateKeyException e) {
            throw new RequestChangedException(e);
        } catch (DbActionExecutionException e) {
            if (e.getCause() instanceof DuplicateKeyException) {
                throw new RequestChangedException(e);
            }
            throw e;
        }
    }

    private static FilmRequest toDomain(FilmRequestRow row) {
        var film = new Film(new TmdbId(row.tmdbId()), row.title(), row.year(), row.posterPath());
        return FilmRequest.restore(film, row.version(), row.status(), row.supporters().stream()
                .map(it -> new Supporter(new Person(it.userId(), it.name()), it.requestedAt())).toList());
    }

    private static FilmRequestRow toRow(FilmRequest request) {
        Film film = request.film();
        return new FilmRequestRow(film.id().value(), request.version(), film.title(), film.year(), film.posterPath(),
                request.decision(), request.supporters().stream()
                .map(it -> new FilmRequestRow.SupporterRow(it.person().id(), it.person().name(), it.since()))
                .collect(Collectors.toSet()));
    }
}
