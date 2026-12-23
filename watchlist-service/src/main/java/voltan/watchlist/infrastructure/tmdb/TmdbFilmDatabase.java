package voltan.watchlist.infrastructure.tmdb;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import org.jspecify.annotations.Nullable;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import voltan.watchlist.domain.Film;
import voltan.watchlist.domain.FilmDatabase;
import voltan.watchlist.domain.FilmDatabaseUnavailableException;
import voltan.watchlist.domain.FilmTitle;
import voltan.watchlist.domain.TmdbId;

class TmdbFilmDatabase implements FilmDatabase {

    private final RestClient client;

    TmdbFilmDatabase(RestClient.Builder builder, TmdbProperties properties) {
        this.client = builder.baseUrl(properties.url())
                .defaultHeaders(headers -> headers.setBearerAuth(properties.token()))
                .build();
    }

    @Override
    public List<Film> search(String title, @Nullable Integer year) {
        return ask(() -> client.get()
                .uri(uri -> {
                    uri.path("/search/movie").queryParam("query", "{title}");
                    if (year != null) {
                        uri.queryParam("primary_release_year", year);
                    }
                    return uri.build(title);
                })
                .retrieve()
                .requiredBody(SearchResults.class)
                .toFilms());
    }

    @Override
    public Optional<Film> find(TmdbId id) {
        return ask(() -> {
            try {
                return Optional.of(client.get().uri("/movie/{id}", id.value()).retrieve()
                        .requiredBody(Movie.class).toFilm());
            } catch (HttpClientErrorException.NotFound e) {
                return Optional.empty();
            }
        });
    }

    private static <T> T ask(Supplier<T> question) {
        try {
            return question.get();
        } catch (RestClientException e) {
            throw new FilmDatabaseUnavailableException("TMDB did not answer: " + e.getMessage(), e);
        }
    }

    record SearchResults(@Nullable List<Movie> results) {

        List<Film> toFilms() {
            return results == null ? List.of() : results.stream().filter(Movie::hasTitle).map(Movie::toFilm).toList();
        }
    }

    record Movie(
            int id,
            @Nullable String title,
            @JsonProperty("original_title") @Nullable String originalTitle,
            @JsonProperty("release_date") @Nullable String releaseDate,
            @JsonProperty("poster_path") @Nullable String posterPath,
            @JsonProperty("vote_count") @Nullable Integer voteCount) {

        boolean hasTitle() {
            return title != null && !title.isBlank();
        }

        Film toFilm() {
            // TMDB sends an empty date for films without one
            Integer year = releaseDate != null && releaseDate.matches("\\d{4}-.*")
                    ? Integer.valueOf(releaseDate.substring(0, 4)) : null;
            FilmTitle original = originalTitle == null || originalTitle.isBlank() ? null : new FilmTitle(originalTitle);
            return new Film(new TmdbId(id), new FilmTitle(title), original, year, posterPath,
                    voteCount == null ? 0 : voteCount);
        }
    }
}
