# PLAY MAX shared Firebase catalogue contract

Both Android apps use the existing Firebase project and the same Firestore collections.

## Collections
- `content/{contentId}`: one movie or series document.
- `content/{contentId}/episodes/{episodeId}`: episode documents for a series.

## Content document fields
| Field | Type | Purpose |
|---|---|---|
| title | string | Display title |
| type | string | `movie` or `series` |
| series | boolean | Compatibility flag |
| status | string | `published`, `draft`, or `hidden`; consumer reads published only |
| year | string/number | Release year |
| genres | string[] | Genres |
| description | string | Overview |
| tmdbId | string | TMDb movie/TV ID |
| tmdbRating | string/number | TMDb rating |
| poster | string | Poster URL |
| homeBannerImage | string | Home hero image |
| detailsBannerImage | string | Details backdrop |
| playerBannerImage | string | Player artwork |
| continueWatchingImage | string | Continue Watching artwork |
| trailerUrl | string | Trailer URL |
| director | map | name, role, photo, tmdbPersonId |
| cast | map[] | name, character, role, photo, tmdbPersonId |
| audioLanguages | string[] | Audio languages |
| audioTrackCount | number | Audio track count |
| audioChannels | string | Audio format/channels |
| subtitleLanguages | string[] | Subtitle languages |
| subtitleTrackCount | number | Subtitle count |
| stream_url | string | Default stream URL |
| streamQualityUrls | map<string,string> | Streaming URLs by quality |
| downloadQualityUrls | map<string,string> | Direct download URLs by quality |
| languages | string[] | Language filter tags |
| comingSoon | boolean | Coming Soon flag |
| releaseDate | string | Release date |
| uploadedAt | number | Upload timestamp |
| newHotPublishedAt | number | New & Hot timestamp |

## Episode fields
`season`, `seasonNumber`, `number`, `episodeNumber`, `title`, `overview`, `airDate`, `poster`, `tmdbEpisodeId`, `url`, `stream_url`, and optional `downloadQualityUrls`.

## Data flow and security
- Admin authenticates with Firebase Auth, fetches TMDb metadata, and writes content/episodes to Firestore.
- User App reads published content and episode metadata from Firestore; it must not contain a TMDb credential.
- Firestore rules must enforce Admin-only writes and the intended consumer read access. UI filtering is not a security boundary.
- Keep image fields as hosted URLs, not large base64 payloads.
- The Admin build currently injects a TMDb credential at build time. Keep it out of source control/build logs and restrict it in TMDb settings; a backend proxy is preferable for stronger secrecy.
