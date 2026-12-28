# Voltan

Upload your Letterboxd watchlist and see which films are on the Jellyfin server and which are not available.

## Run it

Needs Podman with podman-compose, Java 25, Maven and Node.

```sh
make up      # start everything in the background
make down    # stop it, keeping accounts and watchlists
make         # list the other commands
```

Open <http://localhost:8080>. The first run creates `.env` with random passwords; `.env.example` explains
every setting. Sign in as `admin` with the
`VOLTAN_ADMIN_PASSWORD` from that file, or register a new account. `samples/watchlist.csv` is a file to try.

### On the home network

Set `VOLTAN_PUBLIC_URL` in `.env` to the address people will type, such as `http://192.168.1.50:8080`, and run
`make restart`.
Only that address works for signing in, so `localhost` stops working once it is changed.

This is plain HTTP, so passwords cross the wifi unencrypted. HTTPS arrives with the Google sign-in step.

### On the server

`make server-up` runs everything in containers. The server needs only Podman, podman-compose, curl, openssl and make.

1. Copy this folder to the server, without `.env`.
2. Run `./scripts/init-env.sh`, then set `VOLTAN_PUBLIC_URL`, `JELLYFIN_URL`, `JELLYFIN_API_KEY` and `TMDB_TOKEN` in `.env`.
   When Jellyfin runs on the same machine, its address is `http://host.containers.internal:8096`, not `localhost`.
3. Run `make server-up`, and again after every change to update.
4. Run `make server-boot` once, so Voltan starts with the machine.

Only port 8080 is reachable from other devices, so a firewall has to allow that one. For the Keycloak admin console, run
`ssh -L 8081:localhost:8081 your-server` and open <http://localhost:8081/auth/admin/>.

### Real data

Without these in `.env`, the services use small built-in samples:

| Setting | Where it comes from |
|---|---|
| `JELLYFIN_URL`, `JELLYFIN_API_KEY` | Jellyfin dashboard, API Keys |
| `TMDB_TOKEN` | themoviedb.org account settings, API, "API Read Access Token" |

### Without a Jellyfin server

Set `MOCK_JELLYFIN_WATCHLIST` in `.env` to the path of a `watchlist.csv`. A mock Jellyfin then starts with everything
else and owns about 60% of those films, always the same ones. It needs `TMDB_TOKEN` the first time. Setting
`JELLYFIN_URL` switches it off.

## Parts

| Part | Port | Job |
|---|---|---|
| `gateway` | 8080 | The only address browsers use. Login, sessions, routing |
| `library-service` | 8082 | Copies the Jellyfin catalogue every 15 minutes and answers "do we have these?" |
| `watchlist-service` | 8083 | Reads the CSV, matches films to TMDB, combines them with availability |
| `request-service` | 8084 | The queue of films people would like added |
| `web` | 5173 | React app, served through the gateway |
| Keycloak | 8081 | Accounts. Admin console at <http://localhost:8081/auth/admin/>, on the server only |
| Postgres | 5432 | One database each for Keycloak and the three services |

Films are matched by title and year. When several fit, one is chosen only if it is far better known than the others.
Anything else is shown as "Needs matching", to be picked by hand, and that choice survives later uploads.

### Requests

People paste a Letterboxd link, a `boxd.it` short link or its code, or a title, and confirm which film they mean. They
can also press Request on a missing film in their watchlist. There is one request per film, which others join. An admin
approves or declines it, and it shows as available once the library has the film. Approving does not download anything.

Letterboxd pages are never opened: the film is named in the link itself. Short links are only asked where they point.

### The APIs

Every API starts as an OpenAPI contract in `api/`. The build generates from it:

- the interface each controller implements, and the request and response classes
- the client that `watchlist-service` and `request-service` use to ask `library-service`
- the frontend's types, with `make api-types`, which are committed

Only what an endpoint answers with is called a `…Response`, named after what it holds, and no two endpoints share one
because their fields happen to match. What is inside a response has a plain name, like `FilmSummary`.

So to change an API, change its contract first. The code then stops compiling wherever it no longer fits.

### Inside the services

`library-service`, `watchlist-service` and `request-service` have the same layers. `ArchitectureTest` fails the build when one
reaches the wrong way, when a controller does not implement its contract, or when a repository is not Spring Data:

| Package | Holds |
|---|---|
| `controller` | Implements the contract, answers with a `ResponseEntity`, and turns exceptions into problem details |
| `service` | The rules. Takes entities from repositories and returns responses |
| `repository` | Spring Data interfaces |
| `entity` | One record per table |
| `client`, `parser` | Jellyfin, boxd.it links, CSV files |
| `api`, `dto` | Generated from the contract, so not in the repository |

`common` holds what they share: security, the TMDB client and the library client.

To add another:

| What | Where |
|---|---|
| Media server | Implement `MediaServerClient`, choose it in `MediaServerConfig` |
| Watchlist format | Implement `WatchlistFileParser` |
| Service behind the gateway | List it under `voltan.services` in the gateway's `application.yaml` |

## Tests

```sh
make test        # everything; the database tests start Postgres in Podman
make coverage    # the same, with coverage reports
make storybook   # browse the components
```
