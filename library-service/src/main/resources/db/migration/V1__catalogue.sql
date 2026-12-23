CREATE TABLE movie (
    jellyfin_id text PRIMARY KEY,
    title       text NOT NULL,
    year        int,
    tmdb_id     int,
    imdb_id     text
);
CREATE INDEX movie_tmdb_id ON movie (tmdb_id);

-- A single row describing the last successful sync
CREATE TABLE library_sync (
    id          int PRIMARY KEY DEFAULT 1 CHECK (id = 1),
    source      text NOT NULL,
    movie_count int NOT NULL,
    finished_at timestamptz NOT NULL
);
