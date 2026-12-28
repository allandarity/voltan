package voltan.library.repository;

import java.util.List;
import org.springframework.data.jdbc.repository.query.Query;
import org.springframework.data.repository.ListCrudRepository;
import voltan.library.entity.Movie;

public interface MovieRepository extends ListCrudRepository<Movie, String> {

    List<Movie> findAllByOrderByTitleAscYearAsc();

    /** An array rather than IN, which would need a parameter for each film on a long watchlist. */
    @Query("SELECT DISTINCT tmdb_id FROM movie WHERE tmdb_id = ANY(:tmdbIds) ORDER BY tmdb_id")
    List<Integer> findTmdbIdsIn(Integer[] tmdbIds);
}
