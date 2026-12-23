CREATE TABLE watchlist_item (
    id             uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id        text NOT NULL,
    letterboxd_uri text NOT NULL,
    title          text NOT NULL,
    year           int,
    added_on       date,
    tmdb_id        int,
    poster_path    text,
    UNIQUE (user_id, letterboxd_uri)
);
