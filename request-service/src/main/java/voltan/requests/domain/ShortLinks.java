package voltan.requests.domain;

import java.util.Optional;

/** Follows boxd.it links. */
public interface ShortLinks {

    /** Empty when the link leads nowhere, or to something that is not a film. */
    Optional<FilmReference.Page> follow(FilmReference.ShortLink link);
}
