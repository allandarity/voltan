package voltan.requests.infrastructure.persistence;

import org.springframework.data.repository.ListCrudRepository;

interface FilmRequestRows extends ListCrudRepository<FilmRequestRow, Integer> {
}
