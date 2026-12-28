package voltan.library.repository;

import java.util.Optional;
import org.springframework.data.jdbc.repository.query.Query;
import org.springframework.data.repository.CrudRepository;
import voltan.library.entity.LibrarySync;

public interface LibrarySyncRepository extends CrudRepository<LibrarySync, Integer> {

    @Query("SELECT * FROM library_sync")
    Optional<LibrarySync> findLatest();
}
