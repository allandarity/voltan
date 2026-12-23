package voltan.watchlist.domain;

import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Everything one person wants to watch. This is the aggregate root: items only change through it, and it is loaded and
 * saved as a whole.
 */
public final class Watchlist {

    /** What an import did to the list. */
    public record Changes(int added, int removed) {
    }

    private final OwnerId owner;
    private final int version;
    private Map<LetterboxdUri, WatchlistItem> items;

    private Watchlist(OwnerId owner, int version, Collection<WatchlistItem> items) {
        this.owner = owner;
        this.version = version;
        this.items = items.stream().collect(Collectors.toMap(
                item -> item.listed().uri(), item -> item, (first, second) -> first, LinkedHashMap::new));
    }

    public static Watchlist emptyFor(OwnerId owner) {
        return new Watchlist(owner, 0, List.of());
    }

    /** For repositories. The version reveals when someone else saved the list in the meantime. */
    public static Watchlist restore(OwnerId owner, int version, Collection<WatchlistItem> items) {
        return new Watchlist(owner, version, items);
    }

    /** Mirrors a new export. Films still listed keep their match, which is what preserves choices made by hand. */
    public Changes replaceWith(Collection<ListedFilm> export) {
        var next = new LinkedHashMap<LetterboxdUri, WatchlistItem>();
        for (ListedFilm listed : export) {
            WatchlistItem existing = items.get(listed.uri());
            next.putIfAbsent(listed.uri(), existing == null ? WatchlistItem.add(listed) : existing.relistedAs(listed));
        }
        int kept = (int) next.keySet().stream().filter(items::containsKey).count();
        var changes = new Changes(next.size() - kept, items.size() - kept);
        items = next;
        return changes;
    }

    public List<ListedFilm> unmatchedAmong(Collection<ListedFilm> export) {
        return export.stream()
                .filter(listed -> Optional.ofNullable(items.get(listed.uri())).filter(WatchlistItem::isMatched).isEmpty())
                .toList();
    }

    /** Fills in matches that were found automatically. Never overrides one that is already there. */
    public void identify(Map<LetterboxdUri, Film> found) {
        found.forEach((uri, film) -> items.computeIfPresent(uri,
                (key, item) -> item.isMatched() ? item : item.matchedTo(film)));
    }

    /** The owner's own choice, which does override. */
    public void matchByHand(ItemId id, Film film) {
        WatchlistItem item = items.values().stream().filter(candidate -> candidate.id().equals(id)).findFirst()
                .orElseThrow(() -> new ItemNotOnWatchlistException(id));
        items.put(item.listed().uri(), item.matchedTo(film));
    }

    public List<WatchlistItem> newestFirst() {
        return items.values().stream()
                .sorted(Comparator.comparing((WatchlistItem item) -> item.listed().addedOn(),
                                Comparator.nullsLast(Comparator.reverseOrder()))
                        .thenComparing(item -> item.listed().title().value()))
                .toList();
    }

    public Set<TmdbId> identifiedFilms() {
        return items.values().stream().flatMap(item -> item.tmdbId().stream()).collect(Collectors.toSet());
    }

    public int unmatchedCount() {
        return (int) items.values().stream().filter(item -> !item.isMatched()).count();
    }

    public int size() {
        return items.size();
    }

    public OwnerId owner() {
        return owner;
    }

    public int version() {
        return version;
    }
}
