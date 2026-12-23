package voltan.requests.domain;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;

/**
 * A film people would like added. There is one request per film: whoever asks later joins the first. This is the
 * aggregate root, so supporters and the decision only change through it.
 */
public final class FilmRequest {

    private final Film film;
    private final int version;
    private final List<Supporter> supporters;
    private Decision decision;

    private FilmRequest(Film film, int version, Decision decision, Collection<Supporter> supporters) {
        if (supporters.isEmpty()) {
            throw new IllegalArgumentException("A request needs someone who made it");
        }
        this.film = film;
        this.version = version;
        this.decision = decision;
        this.supporters = new ArrayList<>(supporters);
        this.supporters.sort(Comparator.comparing(Supporter::since));
    }

    public static FilmRequest open(Film film, Person person, Instant now) {
        return new FilmRequest(film, 0, Decision.PENDING, List.of(new Supporter(person, now)));
    }

    /** For repositories. The version reveals when someone else saved the request in the meantime. */
    public static FilmRequest restore(Film film, int version, Decision decision, Collection<Supporter> supporters) {
        return new FilmRequest(film, version, decision, supporters);
    }

    /** Asking twice changes nothing. */
    public void join(Person person, Instant now) {
        if (decision == Decision.DECLINED) {
            throw new RequestDeclinedException(film);
        }
        if (!isSupportedBy(person)) {
            supporters.add(new Supporter(person, now));
        }
    }

    /** @return false when nobody is left who wants the film, so the request should go */
    public boolean leave(Person person) {
        supporters.removeIf(supporter -> supporter.person().id().equals(person.id()));
        return !supporters.isEmpty();
    }

    /** An admin may change their mind either way. */
    public void decide(Decision decision) {
        if (decision == Decision.PENDING) {
            throw new IllegalArgumentException("A decision is to approve or to decline");
        }
        this.decision = decision;
    }

    public boolean isSupportedBy(Person person) {
        return supporters.stream().anyMatch(supporter -> supporter.person().id().equals(person.id()));
    }

    public Instant requestedAt() {
        return supporters.getFirst().since();
    }

    public Film film() {
        return film;
    }

    public int version() {
        return version;
    }

    public Decision decision() {
        return decision;
    }

    public List<Supporter> supporters() {
        return List.copyOf(supporters);
    }
}
