package voltan.requests.repository;

import org.springframework.data.repository.ListCrudRepository;
import voltan.requests.entity.FilmRequest;

public interface FilmRequestRepository extends ListCrudRepository<FilmRequest, Integer> {
}
