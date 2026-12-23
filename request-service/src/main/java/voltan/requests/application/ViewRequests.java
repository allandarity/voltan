package voltan.requests.application;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import voltan.requests.domain.FilmRequest;
import voltan.requests.domain.RequestQueue;
import voltan.requests.domain.RequestStatus;

@Service
public class ViewRequests {

    public record Entry(FilmRequest request, RequestStatus status) {
    }

    private final RequestQueue queue;
    private final Holdings holdings;

    public ViewRequests(RequestQueue queue, Holdings holdings) {
        this.queue = queue;
        this.holdings = holdings;
    }

    /** What still needs a decision comes first, and within that whoever has waited longest. */
    public List<Entry> view() {
        List<FilmRequest> requests = queue.all();
        var held = holdings.among(requests.stream().map(request -> request.film().id()).collect(Collectors.toSet()));
        return requests.stream()
                .map(request -> new Entry(request, RequestStatus.of(request, held)))
                .sorted(Comparator.comparing((Entry entry) -> entry.status() != RequestStatus.PENDING)
                        .thenComparing(entry -> entry.request().requestedAt()))
                .toList();
    }
}
