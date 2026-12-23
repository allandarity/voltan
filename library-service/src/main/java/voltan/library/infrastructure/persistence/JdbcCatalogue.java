package voltan.library.infrastructure.persistence;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import voltan.library.domain.Catalogue;
import voltan.library.domain.CatalogueSnapshot;
import voltan.library.domain.CatalogueSync;
import voltan.library.domain.Movie;
import voltan.library.domain.MovieId;
import voltan.library.domain.TmdbId;

/** Plain SQL rather than an ORM: the catalogue is only ever replaced whole or queried in bulk. */
@Repository
class JdbcCatalogue implements Catalogue {

    private static final int BATCH_SIZE = 500;

    private final JdbcClient jdbc;
    private final JdbcTemplate template;

    JdbcCatalogue(JdbcClient jdbc, JdbcTemplate template) {
        this.jdbc = jdbc;
        this.template = template;
    }

    @Override
    @Transactional
    public CatalogueSync replaceWith(CatalogueSnapshot snapshot) {
        jdbc.sql("DELETE FROM movie").update();
        template.batchUpdate("""
                INSERT INTO movie (jellyfin_id, title, year, tmdb_id, imdb_id) VALUES (?, ?, ?, ?, ?)
                ON CONFLICT (jellyfin_id) DO NOTHING
                """, snapshot.movies(), BATCH_SIZE, (statement, movie) -> {
            statement.setString(1, movie.id().value());
            statement.setString(2, movie.title());
            statement.setObject(3, movie.year());
            statement.setObject(4, movie.tmdbId() == null ? null : movie.tmdbId().value());
            statement.setString(5, movie.imdbId());
        });
        return jdbc.sql("""
                INSERT INTO library_sync (id, source, movie_count, finished_at)
                VALUES (1, :source, (SELECT count(*) FROM movie), now())
                ON CONFLICT (id) DO UPDATE SET source = excluded.source,
                    movie_count = excluded.movie_count, finished_at = excluded.finished_at
                RETURNING source, movie_count, finished_at
                """).param("source", snapshot.source()).query(JdbcCatalogue::toSync).single();
    }

    @Override
    public List<Movie> movies() {
        return jdbc.sql("SELECT jellyfin_id, title, year, tmdb_id, imdb_id FROM movie ORDER BY title, year")
                .query(JdbcCatalogue::toMovie).list();
    }

    @Override
    public Set<TmdbId> heldAmong(Collection<TmdbId> wanted) {
        return new HashSet<>(jdbc.sql("SELECT DISTINCT tmdb_id FROM movie WHERE tmdb_id = ANY(:ids)")
                .param("ids", wanted.stream().map(TmdbId::value).toArray(Integer[]::new))
                .query((row, n) -> new TmdbId(row.getInt("tmdb_id"))).list());
    }

    @Override
    public Optional<CatalogueSync> lastSync() {
        return jdbc.sql("SELECT source, movie_count, finished_at FROM library_sync")
                .query(JdbcCatalogue::toSync).optional();
    }

    private static Movie toMovie(ResultSet row, int n) throws SQLException {
        Integer tmdbId = row.getObject("tmdb_id", Integer.class);
        return new Movie(new MovieId(row.getString("jellyfin_id")), row.getString("title"),
                row.getObject("year", Integer.class), tmdbId == null ? null : new TmdbId(tmdbId),
                row.getString("imdb_id"));
    }

    private static CatalogueSync toSync(ResultSet row, int n) throws SQLException {
        return new CatalogueSync(row.getString("source"), row.getInt("movie_count"),
                row.getObject("finished_at", OffsetDateTime.class).toInstant());
    }
}
