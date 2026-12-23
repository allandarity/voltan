// Pretends to be a Jellyfin server that owns some of the films on a Letterboxd watchlist.
// Usage: TMDB_TOKEN=... node server.mjs path/to/watchlist.csv
import { createHash } from 'node:crypto'
import { existsSync, readFileSync, writeFileSync } from 'node:fs'
import { createServer } from 'node:http'

const PORT = 8096
const API_KEY = process.env.JELLYFIN_API_KEY || 'mock-key'
const OWNED_PERCENT = 60
const cacheFile = new URL('./movies.json', import.meta.url)

const digest = (text) => createHash('md5').update(text).digest()

/** Handles quoted fields, which is all a Letterboxd export needs. */
function parseCsv(text) {
  const rows = [...text.replace(/^\uFEFF/, '').matchAll(/((?:"(?:[^"]|"")*"|[^",\r\n]*)(?:,|(?=\r?\n|$)))+/g)]
    .map(([line]) => [...line.matchAll(/("(?:[^"]|"")*"|[^",]*)(?:,|$)/g)].map(([, f]) => f.replace(/^"|"$/g, '').replaceAll('""', '"')))
    .filter((row) => row.length > 1)
  const [header, ...body] = rows
  return body.map((row) => Object.fromEntries(header.map((name, i) => [name, row[i] ?? ''])))
}

async function tmdbId({ Name, Year }) {
  const query = new URLSearchParams({ query: Name, ...(Year && { primary_release_year: Year }) })
  const response = await fetch(`https://api.themoviedb.org/3/search/movie?${query}`, {
    headers: { Authorization: `Bearer ${process.env.TMDB_TOKEN}` },
    signal: AbortSignal.timeout(15_000),
  })
  if (!response.ok) throw new Error(`TMDB answered ${response.status}`)
  const { results } = await response.json()
  return results.sort((a, b) => b.vote_count - a.vote_count).find((film) => film.title === Name)?.id
}

async function buildLibrary(csv) {
  // Chosen by hash, so the same films are owned every time
  const owned = parseCsv(csv).filter((film) => digest(film['Letterboxd URI'])[0] < (256 * OWNED_PERCENT) / 100)
  const items = []
  const queue = [...owned]
  await Promise.all(
    Array.from({ length: 8 }, async () => {
      for (let film = queue.shift(); film; film = queue.shift()) {
        const id = await tmdbId(film)
        items.push({
          Id: digest(film['Letterboxd URI']).toString('hex'),
          Name: film.Name,
          Type: 'Movie',
          ...(film.Year && { ProductionYear: Number(film.Year) }),
          // Real libraries also have films Jellyfin could not identify
          ProviderIds: id ? { Tmdb: String(id) } : {},
        })
      }
    }),
  )
  return items.sort((a, b) => a.Name.localeCompare(b.Name))
}

async function loadLibrary(path) {
  const cache = existsSync(cacheFile) ? JSON.parse(readFileSync(cacheFile, 'utf8')) : null
  if (!path || !existsSync(path)) {
    if (cache) return cache.items
    throw new Error(`No watchlist at ${path}`)
  }
  const csv = readFileSync(path, 'utf8')
  const key = digest(csv).toString('hex')
  if (cache?.key === key) return cache.items
  if (!process.env.TMDB_TOKEN) throw new Error('TMDB_TOKEN is needed the first time, to look up film IDs')
  console.log('Looking up film IDs, this happens once per watchlist')
  const items = await buildLibrary(csv)
  writeFileSync(cacheFile, JSON.stringify({ key, items }, null, 1))
  return items
}

const items = await loadLibrary(process.argv[2])

createServer((request, response) => {
  const url = new URL(request.url, 'http://localhost')
  const send = (status, body) => {
    response.writeHead(status, { 'Content-Type': 'application/json' })
    response.end(JSON.stringify(body))
  }
  if (url.pathname === '/System/Info/Public') return send(200, { ServerName: 'Mock Jellyfin', ProductName: 'Jellyfin Server' })
  if (!request.headers.authorization?.includes(`Token="${API_KEY}"`)) return send(401, {})
  if (url.pathname !== '/Items') return send(404, {})
  const start = Number(url.searchParams.get('startIndex') ?? 0)
  const limit = Number(url.searchParams.get('limit') ?? items.length)
  send(200, { Items: items.slice(start, start + limit), TotalRecordCount: items.length, StartIndex: start })
}).listen(PORT, '127.0.0.1', () => console.log(`Mock Jellyfin with ${items.length} films on http://localhost:${PORT}`))
