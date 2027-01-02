# REST API

TrainFyre exposes a REST API under the `/api/v2` prefix. Every URL of the API starts with that prefix.

## Documentation and tools

| Resource | Description |
| --- | --- |
| [OpenAPI specification](api/api-docs.yaml) | Specification of the API (`docs/api/api-docs.yaml`), generated from the running application |
| [OpenAPI documentation in HTML](https://raw.githack.com/codeurjc-students/2026-TrainFyre/main/docs/api/api-docs.html) | The same specification rendered with Swagger UI (`docs/api/api-docs.html`) |
| [Postman collection](api/TrainFyre.postman_collection.json) | One example request for every operation |
| Swagger UI | `https://localhost/swagger-ui.html`, only in the development version |

To use the Postman collection, import it, disable the verification of SSL certificates (the local certificate is self-signed) and run the sign-in request first: it stores the access token in the `accessToken` variable, which the other requests use. The credentials are the ones of the sample administrator of the development version (see [Execution](EXECUTION.md#sample-data)).

## Authentication

`POST /api/v2/auth/login` returns a JWT access token that has to be sent in the following requests:

```http
Authorization: Bearer <accessToken>
```

The token is signed with RS256 and expires after 15 minutes. Roles are `USER` and `ADMIN`.

`POST /api/v2/auth/refresh` exchanges a token that is still valid for another one, with the current roles of the account. A session can be renewed for 12 hours since the sign-in; after that, or if the password has changed since the sign-in, the answer is `401` and the user has to sign in again. A token that was already issued is valid until it expires, up to 15 minutes, even if the password changes.

## Endpoints

Every operation that creates something answers `201 Created` with its URL in the `Location` header.

*Owner* means that the identifier in the URL must be the one of the authenticated user. The `me` variants use the identifier of the token.

### Users and authentication

| Method | URL | Access | Success | Description |
| --- | --- | --- | --- | --- |
| POST | `/api/v2/auth/login` | Public | 200 | Sign in and get an access token |
| POST | `/api/v2/auth/refresh` | Authenticated | 200 | Get another access token before the current one expires |
| POST | `/api/v2/auth/password-recovery` | Public | 202 | Send a link to choose another password; the answer does not tell whether the address has an account |
| POST | `/api/v2/auth/password-reset` | Public | 204 | Change the password with the token of the link (30 minutes, one use) |
| POST | `/api/v2/users` | Public | 201 | Register a user and send the confirmation email |
| POST | `/api/v2/users/email-confirmation` | Public | 204 | Confirm an address with the token of the link |
| POST | `/api/v2/users/me/confirmation-email`, `/api/v2/users/{id}/confirmation-email` | Owner | 202 | Send the confirmation link again |
| GET | `/api/v2/users/me`, `/api/v2/users/{id}` | Owner | 200 | Details of the user |
| PUT | `/api/v2/users/me`, `/api/v2/users/{id}` | Owner | 204 | Change the email or the password, which need `currentPassword`, or the alert subscriptions |
| DELETE | `/api/v2/users/{id}` | Owner | 204 | Delete the account, which needs `currentPassword` in the body. Another password answers 403 |

### Avatars

| Method | URL | Access | Success | Description |
| --- | --- | --- | --- | --- |
| GET | `/api/v2/avatars/me`, `/api/v2/avatars/{id}` | Owner or `ADMIN` | 200 | Download the avatar |
| PUT | `/api/v2/avatars/me`, `/api/v2/avatars/{id}` | Owner or `ADMIN` | 204 | Upload the avatar: a PNG, JPEG or WebP picture of up to 2 MB |
| DELETE | `/api/v2/avatars/me`, `/api/v2/avatars/{id}` | Owner or `ADMIN` | 204 | Delete the avatar |

### Incidences

| Method | URL | Access | Success | Description |
| --- | --- | --- | --- | --- |
| GET | `/api/v2/incidences` | Public | 200 | Paginated list of incidences, of a map with `provider` and `mapExternalId`, or only the current ones with `current=true` |
| POST | `/api/v2/incidences` | `ADMIN` | 201 | Create an incidence |
| GET | `/api/v2/incidences/{id}` | Public | 200 | Details of an incidence |
| PUT | `/api/v2/incidences/{id}` | `ADMIN` | 204 | Update an incidence |
| DELETE | `/api/v2/incidences/{id}` | `ADMIN` | 204 | Delete an incidence. One that comes from a provider does not come back with its next reading |

With `current=true` the list has the incidences that have begun and not ended. A notice without a duration, which only says that something happened, is current for 6 hours.

### Maps and lines

A map has two addresses: `/api/v2/maps/{mapId}`, with the identifier of TrainFyre, and `/api/v2/maps/sources/{provider}/{externalId}`, with the ones of its provider. A line also has two: `/lines/{lineId}` and `/lines/external/{lineExternalId}`. Every operation of the table works with any combination; `{map}` and `{line}` stand for them.

| Method | URL | Access | Success | Description |
| --- | --- | --- | --- | --- |
| GET | `/api/v2/maps` | Public | 200 | Slice of maps, without their lines. With one or more `lineId`, only the maps that have any of those lines |
| POST | `/api/v2/maps` | `ADMIN` | 201 | Create a map, with or without lines |
| GET | `{map}` | Public | 200 | A map with its lines |
| PUT | `{map}` | `ADMIN` | 204 | Replace the data of the map |
| DELETE | `{map}` | `ADMIN` | 204 | Delete the map and its lines |
| PUT, DELETE | `{map}/bounds` | `ADMIN` | 204 | Set or remove the geographic bounds |
| GET | `{map}/geometry` | Public | 200 | The path of every line as a GeoJSON `FeatureCollection` |
| GET | `{map}/stops` | Public | 200 | The stops of the map and the ones where each line stops |
| GET | `{map}/lines` | Public | 200 | The lines of the map |
| POST | `{map}/lines` | `ADMIN` | 201 | Add a line |
| GET | `{map}{line}` | Public | 200 | A line |
| PATCH | `{map}{line}` | `ADMIN` | 204 | Change the name, the type or the colors of a line |
| DELETE | `{map}{line}` | `ADMIN` | 204 | Delete a line |
| GET | `{map}{line}/geometry` | Public | 200 | The path of the line as a GeoJSON `Feature` |
| PUT, DELETE | `{map}{line}/geometry` | `ADMIN` | 204 | Set (`MultiLineString`) or remove the path of a line |

### Statistics

| Method | URL | Access | Success | Description |
| --- | --- | --- | --- | --- |
| GET | `/api/v2/statistics` | Public | 200 | The statistic of a map, or of one line with `lineId` |
| GET | `/api/v2/statistics/days` | Public | 200 | The statistic of each day of a period, in order, of a map or of one line with `lineId`. The days without a statistic are left out |
| GET | `/api/v2/statistics/lines` | Public | 200 | The statistics of every line of a map |
| GET | `/api/v2/statistics/range` | Public | 200 | The first and the last day with statistics of a map; 404 while it has none |
| GET | `/api/v2/statistics/punctuality` | Public | 200 | How the trips of a map, or of one line with `lineId`, arrived in a period, and its reliability score |
| GET | `/api/v2/statistics/punctuality/lines` | Public | 200 | The same for every line of a map, also the ones without trips |

### Trips

A line is addressed by its source, with `provider`, `mapExternalId` and `lineExternalId`. If one of them is blank, the answer is 400.

| Method | URL | Access | Success | Description |
| --- | --- | --- | --- | --- |
| GET | `/api/v2/trips/running` | Public | 200 | Where the vehicles of a line are now, and how late |
| GET | `/api/v2/trips/departures` | Public | 200 | The next departures of a line from the stop `stopExternalId` |

### State of the sources

| Method | URL | Access | Success | Description |
| --- | --- | --- | --- | --- |
| GET | `/api/v2/sources` | `ADMIN` | 200 | The last good reading and the last error of each source of each provider |

### Which lists have pages

The incidences and the maps are answered in pages, because their number grows. The lines and the stops of a map, its statistics by line or by day, the running trains, the departures and the sources are answered whole: they are closed sets, limited by the network or by the period, and the page that shows them needs them all at once, to draw a map or a chart.

Outside `/api`, `GET /actuator/health` tells whether the application is working and `GET /actuator/info` its version.

## Examples

**Register**

```http
POST /api/v2/users
Content-Type: application/json

{ "email": "new.user@example.com", "password": "a-long-password-123" }
```

The password has between 12 and 128 characters. The response is `201 Created` with `{"id": "<uuid>"}`, and the URL of the user in the `Location` header. New users have the `USER` role and can sign in at once, but they receive no alerts until they confirm their address, and the account is deleted if they do not do it in 24 hours.

**Sign in**

```http
POST /api/v2/auth/login
Content-Type: application/json

{ "email": "alice@trainfyre.test", "password": "TrainFyre-dev-Alice-2026!" }
```

```json
{ "accessToken": "eyJhbGciOiJSUzI1NiIs...", "tokenType": "Bearer", "expiresIn": 900 }
```

**Add an alert subscription.** At least one field must be sent. To remove a subscription, send exactly the same object in `alertSubscriptionListToDelete`:

```http
PUT /api/v2/users/me
Authorization: Bearer <accessToken>
Content-Type: application/json

{
  "alertSubscriptionListToAdd": [
    {
      "lines": [256, 259],
      "startTime": "07:00",
      "endTime": "09:30",
      "zone": "Europe/Madrid",
      "daysOfTheWeek": ["MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY"],
      "expiration": "2027-06-30T22:00:00Z"
    }
  ]
}
```

A window starts and ends on the same day, so a night window needs two subscriptions. A subscription is deleted within the hour after its `expiration`.

**List incidences.** The list is paginated with `page` (default `0`) and `size` (300 by default and at most). `provider` and `mapExternalId` choose a map, and `current=true` leaves out the incidences that have ended or have not started:

```http
GET /api/v2/incidences?provider=emt-madrid&mapExternalId=madrid&current=true&page=0&size=1
```

```json
{
  "content": [
    {
      "id": "31c26b9f-a030-4c66-bfe9-97b8084fbb8c",
      "affectedNetwork": { "provider": "emt-madrid", "mapExternalId": "madrid", "lineExternalIds": ["032", "530"] },
      "occurrence": { "timestamp": "2026-12-18T06:00:00+01:00", "duration": "PT757H", "openEnded": false },
      "description": { "name": "Obras en plaza Conde de Casal", "summary": "..." },
      "classification": { "severity": "MODERATE", "cause": "MAINTENANCE" },
      "externalId": "345B2153-1CB3-4052-A688-2DCC59FDAA9E"
    }
  ],
  "page": 0,
  "size": 1,
  "totalElements": 241
}
```

Severities are `CRITICAL`, `HIGH`, `MODERATE`, `LOW` and `INFORMATIONAL`. Causes are `WEATHER`, `MAINTENANCE`, `STRIKE`, `TECHNICAL_PROBLEM`, `MEDICAL_EMERGENCY`, `POLICE_ACTION`, `HOLIDAY` and `OTHER`. Durations use the ISO 8601 format (`PT45M`, `PT1H30M`). An `INFORMATIONAL` incidence can last, but it does not count as affected time in the statistics. When the provider does not say when an incidence ends, `openEnded` is `true`: its duration is only a calculation that moves while the incidence goes on, and should not be shown as its end.

**Create an incidence** (`ADMIN`). To update one, send to its URL only the groups that change:

```http
POST /api/v2/incidences
Authorization: Bearer <accessToken>
Content-Type: application/json

{
  "affectedNetwork": { "provider": "renfe", "mapExternalId": "10", "lineExternalIds": ["C1", "C2"] },
  "occurrence": { "timestamp": "2026-12-23T08:15:00Z", "duration": "PT45M" },
  "description": { "name": "Technical failure", "summary": "Delays caused by a signalling problem." },
  "classification": { "severity": "MODERATE", "cause": "TECHNICAL_PROBLEM" }
}
```

**Create a map** (`ADMIN`). The response is `201 Created` with its identifier in the body and its URL in `Location`:

```http
POST /api/v2/maps
Authorization: Bearer <accessToken>
Content-Type: application/json

{
  "metadata": { "provider": "example", "externalId": "demo", "name": "Demo", "timezone": "Europe/Madrid", "country": "ES" },
  "lines": [
    { "externalId": "L1", "name": { "shortName": "L1", "longName": "North - South" }, "type": "METRO" }
  ]
}
```

Line types are `TRAM`, `METRO`, `RAIL`, `BUS`, `FERRY` and `OTHER`.

**Read the stops of a map.** `stops` has each stop once. `stopSequences` has the main route of each direction, in order, and `stopExternalIds` every stop of the line, also the ones of its other routes. The lists are empty if the file of the provider has no trips of the line:

```http
GET /api/v2/maps/sources/renfe/10/stops
```

```json
{
  "stops": [
    { "externalId": "12006", "stationExternalId": null, "name": "Cercedilla", "latitude": 40.7376129, "longitude": -4.0662985 }
  ],
  "lines": [
    {
      "lineId": 253,
      "externalId": "C9",
      "stopSequences": [
        { "headsign": null, "stopExternalIds": ["12006", "12020", "12023"] },
        { "headsign": null, "stopExternalIds": ["12023", "12020", "12006"] }
      ],
      "stopExternalIds": ["12006", "12020", "12023"]
    }
  ]
}
```

**Read the state of the sources** (`ADMIN`). A source is current if its last good reading is newer than its last error, and a timetable stops being useful after `validUntil`, its last day with trips:

```http
GET /api/v2/sources
Authorization: Bearer <accessToken>
```

```json
[
  {
    "provider": "emt-madrid",
    "kind": "TIMETABLE",
    "lastReadAt": null,
    "lastErrorAt": "2026-12-30T20:58:56.513602Z",
    "lastError": "INCOMPLETE",
    "validUntil": null
  }
]
```

Kinds are `ALERTS`, `TIMETABLE`, `VEHICLE_POSITIONS` and `TRIP_UPDATES`. Errors are `UNREACHABLE` (it does not answer), `INVALID` (its answer cannot be read) and `INCOMPLETE` (days without trips, or with very few). A source that was never read is not in the list.

**Read a statistic.** `granularity` is `DAY`, `WEEK`, `MONTH` or `YEAR`, and `date` is any day of the period:

```http
GET /api/v2/statistics?mapId=d645debd-3a5e-4a53-8f12-0efc22da5529&granularity=DAY&date=2026-12-21
```

The answer has the number of incidences, by severity, cause, start hour and weekday, and their total, longest and affected time. Only periods that are over have statistics; the others answer `404`.

**Read the punctuality and the score.** With the same `granularity` and `date`. Only the days of the period that are over count, and there is an answer also while the period goes on. `byDayPart` has the same figures for each quarter of the day:

```http
GET /api/v2/statistics/punctuality?mapId=ad166fa9-3c87-4fc4-bfeb-12f8217bde42&granularity=DAY&date=2026-12-31
```

```json
{
  "mapId": "ad166fa9-3c87-4fc4-bfeb-12f8217bde42",
  "lineId": null,
  "granularity": "DAY",
  "periodStart": "2026-12-31",
  "periodEnd": "2026-12-31",
  "whole": {
    "trips": 943,
    "known": 650,
    "onTime": 507,
    "cancelled": 5,
    "onTimePercentage": 78,
    "meanLateness": "PT9M46.695652173S",
    "delays": { "UP_TO_3": 413, "UP_TO_5": 94, "UP_TO_10": 98, "UP_TO_15": 26, "OVER_15": 14 },
    "affected": { "CRITICAL": 0, "HIGH": 10, "MODERATE": 0, "LOW": 0, "INFORMATIONAL": 0 },
    "servicePercentage": 98,
    "reliability": 88
  },
  "byDayPart": { "EARLY_MORNING": {}, "MORNING": {}, "AFTERNOON": {}, "NIGHT": {} }
}
```

The figures of `byDayPart` are left out of the example. `known` has the cancelled trips and the ones whose delay is known. On time is 5 minutes late or less, and `meanLateness` is the mean of the others. If less than half of the trips are known, `onTimePercentage`, `meanLateness` and `reliability` are `null`. `affected` does not count the cancelled trips. [How the score is calculated](FUNCTIONALITIES.md#how-the-score-is-calculated) explains `servicePercentage` and `reliability`.

**Read the running trips of a line.** `currentStop` is the position in `stopExternalIds` of the stop where the vehicle is, or that it goes to. What the provider does not say is `null`, and `delaySeconds` is negative if it is early:

```http
GET /api/v2/trips/running?provider=renfe&mapExternalId=10&lineExternalId=C4
```

```json
[
  {
    "tripExternalId": "1065V27413C4b",
    "stopExternalIds": ["18000", "18101", "18002", "17000", "17001", "17009", "17003", "17004", "17005"],
    "currentStop": 0,
    "status": "STOPPED",
    "latitude": 40.40653991699219,
    "longitude": -3.6895105838775635,
    "platform": "5",
    "delaySeconds": 120,
    "seenAt": "2027-01-01T05:43:26Z"
  }
]
```

The status is `STOPPED`, `ARRIVING` or `IN_TRANSIT`. The list is empty if nothing runs, the line does not exist or its provider does not publish where its vehicles are.

**Read the next departures of a stop.** At most 4 for each destination, plus the cancelled ones between them. `stop` is the position of the stop in `stopExternalIds`, and `expectedAt` is never before `plannedAt`:

```http
GET /api/v2/trips/departures?provider=renfe&mapExternalId=10&lineExternalId=C4&stopExternalId=18000
```

```json
[
  {
    "tripExternalId": "1065V27214C4",
    "stopExternalIds": ["18000", "60100", "37001", "37010", "37002", "37011", "37012"],
    "stop": 0,
    "plannedAt": "2027-01-01T06:06:00Z",
    "expectedAt": "2027-01-01T06:06:00Z",
    "status": "EXPECTED"
  }
]
```

The status is `EXPECTED` (its vehicle is being seen), `SCHEDULED` (only the timetable says it), `UNCONFIRMED` (it should be on its way and nobody has seen it, although others of its line have been) or `CANCELLED`.

**Upload an avatar.** Multipart form with a `file` part. Only PNG, JPEG and WebP images of up to 2 MB are accepted. The server looks at the content, so changing the name or the `Content-Type` of another file does not help:

```bash
curl -k -X PUT https://localhost/api/v2/avatars/me -H "Authorization: Bearer <accessToken>" -F "file=@avatar.png"
```

## Caching

The responses of the map endpoints have an `ETag` and `Cache-Control: no-cache`: a client can keep them, but must ask each time with `If-None-Match` whether they are current, and receives an empty `304 Not Modified` if they are.

The server also [remembers some answers](ARCHITECTURE.md#answers-shared-for-a-while): the trips of a line for 10 seconds and the punctuality of a period for 10 minutes.

## Errors

The errors of the operations are returned as `application/problem+json`. The requests that the security rules reject (`401` without a valid token and `403` without the role) have no body.

| Status | When |
| --- | --- |
| 400 | The request is not valid, the confirmation or recovery link is wrong or has expired, or the avatar file is missing or empty |
| 401 | The access token is missing, invalid or expired, the session can no longer be renewed, or the sign-in credentials are wrong |
| 403 | The role is not enough, the account or avatar belongs to another user, or the current password is wrong |
| 404 | The user, avatar, map, line, geometry, incidence or statistic does not exist |
| 409 | The email, map, line or incidence already exists, or someone else changed the map or the incidence at the same time |
| 413 | The body of the request has more than 1 MB, or the avatar more than 2 MB |
| 415 | The avatar is not a PNG, JPEG or WebP picture |
| 429 | Too many attempts (see [Limits](#limits)). The `Retry-After` header says in how many seconds to try again |
| 503 | Too many passwords are being checked at the same moment. The `Retry-After` header says in how many seconds to try again |

## Limits

The operations that check a password or send an email accept a number of attempts in each period, which begins with the first one:

| What is counted | Limit |
| --- | --- |
| Sign-ins to an account from a connection, also the correct ones | 30 in 15 minutes |
| Failed sign-ins to an account from a connection | 10 in 15 minutes |
| Failed sign-ins to any account from a connection | 100 in 15 minutes |
| Wrong current passwords of an account | 10 in 15 minutes |
| Confirmation links sent to an address | 3 in an hour |
| Recovery links asked for an address, whether or not it has an account | 3 in an hour |
| Registrations, changes of address and links asked from a connection | 50 in an hour |
| Confirmation and recovery links sent, all the accounts together | 100 in a day (`MAIL_ACCOUNT_EMAILS_PER_DAY`) |

A connection is a public IPv4 address or the first 64 bits of an IPv6 one. Its limits are higher because many people can share it, as in a university or a company. The limits of a connection, and the one that counts the correct sign-ins, do not apply to private addresses, such as the ones of a local installation, because any number of people can be behind them. The counters are kept in memory, so they begin again when the application restarts.

The correct sign-ins are counted because checking a password is expensive on purpose: repeating it would keep the server busy. The daily maximum keeps part of the quota of the mail provider, 300 emails a day in the free plan of Brevo, for the notices of the incidences. Once it is reached, everybody gets the same answer, whether or not their address has an account.

An account has at most 20 alerts, and each one 400 lines.

Three situations are accepted as they are, because avoiding them would be worse for the owners of the accounts:

- **Somebody asks for recovery links for the address of another person.** They can use up the 3 links of that hour, but the links only arrive at the owner of the address, and the last one works. Counting them for each connection only would let many connections fill the inbox of one person.
- **The registration tells that an address already has an account**, with a 409. Whoever forgot that they had one needs to know it. The 50 requests in an hour for each connection keep anybody from trying long lists of addresses. The recovery of a password, which does not need it, never tells it.
- **Somebody registers the address of another person.** The account does nothing until the address is confirmed, and it is deleted after 24 hours. The email says to ignore it if the account is not theirs. If they confirm it anyway, whoever registered it still knows the password, until the owner of the address recovers it: the new password closes the open sessions, in 15 minutes at most.

## CORS

These rules apply to `/api/**` only, so the files of the client load from any address that serves them. The published version is served from the same origin as the API and accepts no other one. The application reads others from `TRAINFYRE_CORS_ALLOWED_ORIGINS`, a variable that the published Compose file does not pass to it. The development version accepts `http://localhost:5173`, the Vite development server. The methods are `GET`, `POST`, `PUT`, `PATCH`, `DELETE` and `OPTIONS`, and the headers `Authorization` and `Content-Type`.
