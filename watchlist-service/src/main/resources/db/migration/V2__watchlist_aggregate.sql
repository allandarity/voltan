-- A watchlist becomes a row of its own, whose version detects two changes at the same time
CREATE TABLE watchlist (
    owner_id text PRIMARY KEY,
    version  int NOT NULL
);
INSERT INTO watchlist (owner_id, version) SELECT DISTINCT user_id, 1 FROM watchlist_item;

ALTER TABLE watchlist_item RENAME COLUMN user_id TO owner_id;
ALTER TABLE watchlist_item ADD FOREIGN KEY (owner_id) REFERENCES watchlist ON DELETE CASCADE;
