package voltan.library.infrastructure.mediaserver;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.jspecify.annotations.Nullable;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import voltan.library.domain.CatalogueSnapshot;
import voltan.library.domain.MediaServer;
import voltan.library.domain.MediaServerUnavailableException;
import voltan.library.domain.Movie;
import voltan.library.domain.MovieId;
import voltan.library.domain.TmdbId;

class JellyfinMediaServer implements MediaServer {

    private static final int PAGE_SIZE = 500;

    private final RestClient client;

    JellyfinMediaServer(RestClient.Builder builder, JellyfinProperties properties) {
        this.client = builder.baseUrl(properties.url())
                .defaultHeader("Authorization", "MediaBrowser Token=\"" + properties.apiKey() + "\"")
                .build();
    }

    @Override
    public CatalogueSnapshot takeSnapshot() {
        try {
            return new CatalogueSnapshot("jellyfin", fetchMovies());
        } catch (RestClientException e) {
            throw new MediaServerUnavailableException("Jellyfin could not be read: " + e.getMessage(), e);
        }
    }

    private List<Movie> fetchMovies() {
        var movies = new ArrayList<Movie>();
        while (true) {
            Page page = fetchPage(movies.size());
            page.items().stream().map(Item::toMovie).forEach(movies::add);
            if (page.items().isEmpty() || movies.size() >= page.total()) {
                return movies;
            }
        }
    }

    private Page fetchPage(int start) {
        return client.get()
                .uri(uri -> uri.path("/Items")
                        .queryParam("recursive", true)
                        .queryParam("includeItemTypes", "Movie")
                        .queryParam("fields", "ProviderIds")
                        .queryParam("sortBy", "SortName")
                        .queryParam("startIndex", start)
                        .queryParam("limit", PAGE_SIZE)
                        .build())
                .retrieve()
                .requiredBody(Page.class);
    }

    record Page(@JsonProperty("Items") List<Item> items, @JsonProperty("TotalRecordCount") int total) {
        Page {
            if (items == null) {
                throw new RestClientException("the answer has no item list");
            }
        }
    }

    record Item(
            @JsonProperty("Id") String id,
            @JsonProperty("Name") String name,
            @JsonProperty("ProductionYear") @Nullable Integer year,
            @JsonProperty("ProviderIds") @Nullable Map<String, String> providerIds) {

        Movie toMovie() {
            Map<String, String> ids = providerIds == null ? Map.of() : providerIds;
            return new Movie(new MovieId(id), name, year, tmdbId(ids.get("Tmdb")), ids.get("Imdb"));
        }

        /** People can type anything into this field in Jellyfin. */
        private static @Nullable TmdbId tmdbId(@Nullable String text) {
            return text != null && text.strip().matches("[1-9]\\d{0,8}")
                    ? new TmdbId(Integer.parseInt(text.strip())) : null;
        }
    }
}
