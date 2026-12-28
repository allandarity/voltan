package voltan.library.client;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.jspecify.annotations.Nullable;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import voltan.library.entity.Movie;

class JellyfinClient implements MediaServerClient {

    private static final int PAGE_SIZE = 500;

    private final RestClient client;

    JellyfinClient(RestClient.Builder builder, JellyfinProperties properties) {
        this.client = builder.baseUrl(properties.url())
                .defaultHeader("Authorization", "MediaBrowser Token=\"" + properties.apiKey() + "\"")
                .build();
    }

    @Override
    public MediaServerCatalogue fetchCatalogue() {
        try {
            return new MediaServerCatalogue("jellyfin", fetchMovies());
        } catch (RestClientException e) {
            throw new MediaServerUnavailableException("Jellyfin could not be read: " + e.getMessage(), e);
        }
    }

    private List<Movie> fetchMovies() {
        var movies = new ArrayList<Movie>();
        int read = 0;
        while (true) {
            Page page = fetchPage(read);
            read += page.items().size();
            page.items().stream().filter(Item::isUsable).map(Item::toMovie).forEach(movies::add);
            if (read >= page.total()) {
                return movies;
            }
            if (page.items().isEmpty()) {
                // Taking this for everything would make the rest look deleted
                throw new RestClientException("it stopped after " + read + " of " + page.total() + " films");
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
            @JsonProperty("Id") @Nullable String id,
            @JsonProperty("Name") @Nullable String name,
            @JsonProperty("ProductionYear") @Nullable Integer year,
            @JsonProperty("ProviderIds") @Nullable Map<String, String> providerIds) {

        /** One broken entry should not keep the rest of the library from being updated. */
        boolean isUsable() {
            return id != null && !id.isBlank() && name != null && !name.isBlank();
        }

        Movie toMovie() {
            Map<String, String> ids = providerIds == null ? Map.of() : providerIds;
            return new Movie(id, name, year, tmdbId(ids.get("Tmdb")), ids.get("Imdb"));
        }

        /** People can type anything into this field in Jellyfin. */
        private static @Nullable Integer tmdbId(@Nullable String text) {
            return text != null && text.strip().matches("[1-9]\\d{0,8}")
                    ? Integer.valueOf(text.strip()) : null;
        }
    }
}
