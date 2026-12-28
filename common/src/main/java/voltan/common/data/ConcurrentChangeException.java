package voltan.common.data;

import java.util.function.Supplier;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.relational.core.conversion.DbActionExecutionException;

/** Someone else saved the same thing since it was loaded. */
public class ConcurrentChangeException extends RuntimeException {

    private ConcurrentChangeException(Throwable cause) {
        super("Changed by someone else at the same time", cause);
    }

    /**
     * Runs a change to a versioned entity. Two people changing the same one is noticed by its version, and two people
     * creating it by its primary key.
     */
    public static <T> T detect(Supplier<T> change) {
        try {
            return change.get();
        } catch (OptimisticLockingFailureException | DuplicateKeyException e) {
            throw new ConcurrentChangeException(e);
        } catch (DbActionExecutionException e) {
            if (e.getCause() instanceof DuplicateKeyException) {
                throw new ConcurrentChangeException(e);
            }
            throw e;
        }
    }

    public static void detect(Runnable change) {
        detect(() -> {
            change.run();
            return null;
        });
    }
}
