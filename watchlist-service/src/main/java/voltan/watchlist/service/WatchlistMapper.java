package voltan.watchlist.service;

import voltan.common.film.Film;
import voltan.watchlist.dto.FilmResponse;
import voltan.watchlist.dto.WatchlistFilmResponse;
import voltan.watchlist.entity.WatchlistItem;

final class WatchlistMapper {

    private WatchlistMapper() {
    }

    static WatchlistFilmResponse toResponse(WatchlistItem item) {
        return new WatchlistFilmResponse(item.id(), item.letterboxdUri(), item.title(), item.year(), item.addedOn(),
                item.tmdbId(), item.posterPath());
    }

    static FilmResponse toResponse(Film film) {
        return new FilmResponse(film.tmdbId(), film.title(), film.originalTitle(), film.year(), film.posterPath());
    }
}
