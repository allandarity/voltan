-- One request per film, however many people ask for it
CREATE TABLE film_request (
    tmdb_id     int PRIMARY KEY,
    version     int NOT NULL,
    title       text NOT NULL,
    year        int,
    poster_path text,
    status      text NOT NULL CHECK (status IN ('PENDING', 'APPROVED', 'DECLINED'))
);

CREATE TABLE film_request_supporter (
    tmdb_id      int NOT NULL REFERENCES film_request ON DELETE CASCADE,
    user_id      text NOT NULL,
    name         text NOT NULL,
    requested_at timestamptz NOT NULL,
    PRIMARY KEY (tmdb_id, user_id)
);
