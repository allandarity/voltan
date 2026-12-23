package voltan.watchlist.infrastructure.library;

import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import voltan.watchlist.domain.Library;
import voltan.watchlist.domain.LibraryUnavailableException;
import voltan.watchlist.domain.TmdbId;

/** Asks library-service on behalf of the signed-in user, by passing their token along. */
@Component
class LibraryServiceClient implements Library {

    record Request(Collection<Integer> tmdbIds) {
    }

    record Response(List<Integer> availableTmdbIds) {
    }

    private final RestClient client;

    LibraryServiceClient(RestClient.Builder builder, LibraryProperties properties) {
        this.client = builder.baseUrl(properties.url())
                .requestInterceptor((request, body, execution) -> {
                    if (SecurityContextHolder.getContext().getAuthentication() instanceof JwtAuthenticationToken user) {
                        request.getHeaders().setBearerAuth(user.getToken().getTokenValue());
                    }
                    return execution.execute(request, body);
                })
                .build();
    }

    @Override
    public Set<TmdbId> heldAmong(Set<TmdbId> wanted) {
        if (wanted.isEmpty()) {
            return Set.of();
        }
        try {
            return client.post().uri("/api/library/availability")
                    .body(new Request(wanted.stream().map(TmdbId::value).toList()))
                    .retrieve()
                    .requiredBody(Response.class)
                    .availableTmdbIds().stream().map(TmdbId::new).collect(Collectors.toSet());
        } catch (RestClientException e) {
            throw new LibraryUnavailableException(e);
        }
    }
}
