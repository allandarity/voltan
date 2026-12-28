package voltan.watchlist.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import voltan.common.data.ConcurrentChangeException;
import voltan.common.film.Film;
import voltan.watchlist.dto.WatchlistImportResponse;
import voltan.watchlist.entity.Watchlist;
import voltan.watchlist.entity.WatchlistItem;
import voltan.watchlist.parser.ListedFilm;
import voltan.watchlist.parser.WatchlistFileParser;
import voltan.watchlist.repository.WatchlistItemRepository;
import voltan.watchlist.repository.WatchlistRepository;

/** Makes a watchlist the same as a newer export. */
@Service
public class WatchlistImportService {

    private final WatchlistFileParser parser;
    private final FilmIdentificationService identification;
    private final WatchlistRepository watchlists;
    private final WatchlistItemRepository items;
    private final TransactionTemplate transaction;

    WatchlistImportService(WatchlistFileParser parser, FilmIdentificationService identification,
                           WatchlistRepository watchlists, WatchlistItemRepository items,
                           TransactionTemplate transaction) {
        this.parser = parser;
        this.identification = identification;
        this.watchlists = watchlists;
        this.items = items;
        this.transaction = transaction;
    }

    public WatchlistImportResponse importFile(String ownerId, byte[] file) {
        List<ListedFilm> export = parser.parse(file);
        // Looking films up can take a while, so it happens before the transaction, which then reads the items afresh
        var identified = identification.identify(unmatchedAmong(export, itemsByUri(ownerId)));
        return ConcurrentChangeException.detect(
                () -> transaction.execute(status -> replaceItems(ownerId, export, identified)));
    }

    private WatchlistImportResponse replaceItems(String ownerId, List<ListedFilm> export,
                                                 FilmIdentificationService.Identified identified) {
        watchlists.save(watchlists.findById(ownerId).orElseGet(() -> Watchlist.startedBy(ownerId)));
        Map<String, WatchlistItem> removed = itemsByUri(ownerId);
        int before = removed.size();
        var changed = new ArrayList<WatchlistItem>();
        int unmatched = 0;
        for (ListedFilm listed : export) {
            WatchlistItem existing = removed.remove(listed.letterboxdUri());
            WatchlistItem item = existing == null ? WatchlistItem.of(ownerId, listed) : existing.relistedAs(listed);
            Film film = identified.films().get(listed.letterboxdUri());
            // Never replaces a match that is already there, which may have been chosen by hand
            if (film != null && !item.isMatched()) {
                item = item.matchedTo(film);
            }
            if (!item.equals(existing)) {
                changed.add(item);
            }
            if (!item.isMatched()) {
                unmatched++;
            }
        }
        items.deleteAll(removed.values());
        items.saveAll(changed);
        int kept = before - removed.size();
        return new WatchlistImportResponse(export.size(), export.size() - kept, removed.size(), unmatched,
                identified.failures());
    }

    private static List<ListedFilm> unmatchedAmong(List<ListedFilm> export, Map<String, WatchlistItem> existing) {
        return export.stream().filter(listed -> {
            WatchlistItem item = existing.get(listed.letterboxdUri());
            return item == null || !item.isMatched();
        }).toList();
    }

    private Map<String, WatchlistItem> itemsByUri(String ownerId) {
        return items.findByOwnerId(ownerId).stream()
                .collect(Collectors.toMap(WatchlistItem::letterboxdUri, Function.identity()));
    }
}
