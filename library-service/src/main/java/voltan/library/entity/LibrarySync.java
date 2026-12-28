package voltan.library.entity;

import java.time.Instant;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.PersistenceCreator;
import org.springframework.data.annotation.Transient;
import org.springframework.data.domain.Persistable;
import org.springframework.data.relational.core.mapping.Table;

/** The last time our copy of the catalogue was replaced. There is at most one, replaced along with the films. */
@Table("library_sync")
public record LibrarySync(@Id Integer id, String source, int movieCount, Instant finishedAt)
        implements Persistable<Integer> {

    private static final int ONLY_ID = 1;

    @PersistenceCreator
    public LibrarySync {
    }

    public LibrarySync(String source, int movieCount, Instant finishedAt) {
        this(ONLY_ID, source, movieCount, finishedAt);
    }

    @Override
    public Integer getId() {
        return id;
    }

    @Override
    @Transient
    public boolean isNew() {
        return true;
    }
}
