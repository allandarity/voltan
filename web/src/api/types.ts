// Names for the types generated from the contracts in api/. To change one, change the contract and run make api-types.
import type { components as Gateway } from './generated/gateway'
import type { components as Library } from './generated/library'
import type { components as Requests } from './generated/requests'
import type { components as Watchlist } from './generated/watchlist'

export type Me = Gateway['schemas']['CurrentUserResponse']

export type Movie = Library['schemas']['MovieResponse']
export type LibraryStatus = Library['schemas']['LibraryStatusResponse']

export type Availability = Watchlist['schemas']['Availability']
export type Entry = Watchlist['schemas']['WatchlistEntryResponse']
export type Film = Watchlist['schemas']['FilmResponse']
export type ImportResult = Watchlist['schemas']['WatchlistImportResponse']

export type RequestStatus = Requests['schemas']['RequestStatus']
export type RequestOutcome = Requests['schemas']['RequestOutcome']
export type Verdict = Requests['schemas']['Verdict']
export type FilmRequest = Requests['schemas']['FilmRequestResponse']
export type Candidate = Requests['schemas']['FilmCandidateResponse']
