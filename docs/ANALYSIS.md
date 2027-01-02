# Analysis

This document has the analysis of TrainFyre: its screens, entities, permissions, images, charts, complementary technology and advanced algorithms. It started in Phase 1 and is updated with what the application implements.

## Screen design and navigation

The initial prototype was created in Figma, before the implementation. It has the first design of the main screens: home, status of the lines, incidence list, filters, and profile with its subscriptions.

- [Prototype](https://www.figma.com/design/4TL76NTkyb7FL6PTQH29iN/Trainfyre-maquetaci%C3%B3n?node-id=305-5749&t=TcFFmUE4bhh7lFds-1)

The visual design changed during the development. These are the current screens. The names lead to their screenshots, and [Features](FEATURES.md) shows them all:

| Screen | Address | Access | Content | Leads to |
| --- | --- | --- | --- | --- |
| [Home](images/01-home.png) | `/` | Everyone | Status of the lines of a map, with the geographic map and the current incidences. The [view of a line](images/26-linea.png) has its stops, its trains and the next departures | Incidence detail, registration, sign in, account |
| [Incidence list](images/02-incidencias-lista.png) | `/incidencias` | Everyone | Current incidences or history, with filters | Incidence detail, new incidence (administrator) |
| [Incidence detail](images/04-incidencia-detalle.png) | `/incidencias/<id>` | Everyone | Severity, description, cause, date, duration, affected lines and [impact](images/28-impacto.png) | Incidence list, edition (administrator) |
| [Statistics](images/15-estadisticas.png) | `/estadisticas` | Everyone | Statistics of a map or a line in a period, with its [punctuality and its score](images/27-fiabilidad.png) | The statistics of a line, from the ranking |
| Boxes for other webs | `/insertar` | Everyone | Guide to show the state or the statistics of a line or a map in another web, with its code and a preview | Privacy policy |
| [Registration](images/05-registro.png) | `/registro` | Everyone | Email address and password | Account, sign in |
| [Sign in](images/06-acceso.png) | `/acceso` | Everyone | Email address and password | Account, registration |
| Email confirmation | `/confirmar-correo` | Everyone, with the link of the email | Result of the confirmation | Account, sign in, registration |
| [Account](images/07a-cuenta.png) | `/cuenta` | Registered users | [How the followed lines were last week](images/29-tu-semana.png), access data, profile picture, alert subscriptions and deletion of the account | Home, after deleting it; the statistics of a followed line |
| [New incidence and edition](images/10-admin-incidencia-nueva.png) | `/incidencias/nueva`, `/incidencias/<id>/editar` | Administrators | Form of an incidence | Incidence detail |
| [Users](images/12-admin-usuarios.png) | `/admin/usuarios` | Administrators | Search by identifier and creation of accounts | Account of a user, maps |
| [Maps](images/16-admin-mapas.png) | `/admin/mapas` | Administrators | List of maps | New map, map detail, users |
| New map | `/admin/mapas/nuevo` | Administrators | Form of a map | Map detail |
| [Map detail](images/17-admin-mapa-lineas.png) | `/admin/mapas/<id>` | Administrators | Data of a map and its lines, with their edition and deletion | Maps, after deleting it |
| [Data sources](images/30-admin-fuentes.png) | `/admin/fuentes` | Administrators | State of what each provider publishes | Users, maps |
| [Not found](images/13-no-encontrada.png) | Any other | Everyone | Notice that the address does not exist | Home, incidence list, statistics |

Every screen also has the navigation bar, with the home page, the incidences and the statistics, plus the account or the sign in, and the administration for administrators.

```mermaid
flowchart LR
    home["Home"]
    list["Incidence list"]
    detail["Incidence detail"]
    editor["New incidence<br/>and edition"]
    statistics["Statistics"]
    access["Sign in"]
    register["Registration"]
    confirm["Email confirmation"]
    account["Account"]
    users["Users"]
    maps["Maps"]
    map["New map<br/>and map detail"]
    sources["Data sources"]

    home --> detail
    home --> register
    home --> access
    home --> account
    list <--> detail
    list -- "administrator" --> editor
    detail -- "administrator" --> editor
    editor --> detail
    access <--> register
    access --> account
    register --> account
    confirm --> account
    confirm --> access
    confirm --> register
    users <--> maps
    maps <--> map
    maps <--> sources
    account --> statistics
    home ~~~ statistics
```

## Main entities

| Entity | Main attributes | Relations |
| --- | --- | --- |
| `User` | Email address, password, roles, confirmation of the address | Has alert subscriptions and, optionally, an avatar |
| `AlertSubscription` | Time window, time zone, days of the week, expiration date | Belongs to a user and refers to one or more lines |
| `TransportMap` | Provider, external identifier, name, time zone, country, website, geographic bounds | Has lines |
| `Line` | External identifier, short and long name, type, colors, geographic path | Belongs to a map |
| `Incidence` | Start, duration, name, summary, severity, cause | Affects one or more lines of a map |
| `Trip` | Service day, stops with their planned and real hours, position, delay, cancellation | Belongs to a line of a map |
| `LineServiceDay` | Trips of a line on a day, or the summary of each hour | Refers to a line of a map, and to the incidences only by their severity |
| `Statistic` | Period, number of incidences, their durations, and their distribution by severity, cause, start hour and weekday | Refers to a map or to one of its lines |

An incidence refers to its map and lines by the identifiers of their provider, because an incidence can arrive before its map, or when its provider does not publish it. The complete model and its tables are in [Architecture](ARCHITECTURE.md#domain-model).

## Permissions and roles

| Role | Permissions |
| --- | --- |
| Anonymous | Consult maps, lines, running trips, departures, incidences, statistics and scores; register, sign in and confirm an email address |
| Registered (`USER`) | The same, and manage the own account, profile picture and alert subscriptions |
| Administrator (`ADMIN`) | The same, and create, edit and delete incidences, maps and lines, manage any profile picture, and consult the state of the data sources |

Each role can only do what it needs. A user account belongs to its owner: not even an administrator can read, change or delete the account of another person. The backend checks every permission, and the web client only hides what a role cannot use. The operations are detailed in [Permissions implemented in the backend](FUNCTIONALITIES.md#permissions-implemented-in-the-backend).

## Images

The users can upload one image, their profile picture (avatar), in PNG, JPEG or WebP format and of up to 2 MB. It is stored in an S3-compatible object storage and not in the database.

## Charts and statistical visualization

The statistics page has these charts, for a map or one of its lines and for a day, week, month or year:

| Chart | Information |
| --- | --- |
| Columns | Incidences by the hour and by the weekday they start |
| Horizontal bars | Incidences by severity and by cause |
| Columns, with the average as a line | Evolution of the number of incidences, or of the affected time, over the last periods |
| Horizontal bars | Ranking of the lines with the most affected time, the most incidences or the lowest score |
| Horizontal bars | The two parts of the score, the trains by how late they arrived, and the punctuality of each part of the day |
| Stamp | The score of a map or a line in the period |

Every chart also shows its values as text. The home page represents the status of the lines on a geographic map.

## Complementary technology

- **Email**: confirmation of the address of an account, and alerts to the users subscribed to the lines that an incidence affects. It is sent through SMTP.
- **External data sources**: the maps of EMT Madrid, Metro de Madrid and the *Cercanías* networks of Renfe in all Spain (GTFS), with their stops, and the timetables of EMT Madrid and Renfe are read every 12 hours; the incidences of EMT Madrid and Renfe (GTFS-Realtime), every minute, and the trains of Renfe, every 20 seconds.
- **Geographic map**: MapLibre draws the paths of the lines over a map of OpenStreetMap that the application serves itself.

## Advanced algorithm or query

The application processes its data beyond creating, reading, updating and deleting them:

- **Statistics of the incidences.** `IncidenceMetricsCalculator` cuts each incidence to the part that falls inside a day of the time zone of its map, which lasts 23 or 25 hours when the clocks change. It counts the time of several incidences at once only once. The days are then compacted into weeks, months and years, so the statistics remain when the [incidences are deleted](ARCHITECTURE.md#storage-of-the-incidences).
- **Users affected by an incidence.** `AlertSubscription` decides if the part of the incidence that has not finished overlaps a time window of the subscribed days, in the time zone of the subscription and before it expires. Each user is told [once about each real change](ARCHITECTURE.md#changes-of-the-incidences-and-their-alerts).
- **One map for each *Cercanías* network.** Renfe publishes all of them in the same file and they are not connected to each other, so each one is a map, whose identifier is the number of the network that its incidences also use. A network that Renfe adds is imported without changing the code, named by its first line until it is given a name; one that the file no longer holds keeps its map, so an incomplete file deletes nothing.
- **Normalization of the notices.** Each provider publishes them in its own way. A notice that EMT Madrid repeats for many lines becomes one incidence with all of them, and Renfe only gives a text, from which the severity, the cause and the dates are deduced. A single train that does not run is moderate, because its line still runs; high is for a line or a section without service. Renfe says that a problem is solved with another notice, which only informs; the one of the problem keeps its own duration. Each time window that it announces is an incidence, created when it is the current or the next one.
- **Delay of the trains.** Renfe says where each train is and when it expects it at the next stop, but not its real hours. `Trip` deduces them from what changes between two close readings, and the [delay](ARCHITECTURE.md#from-the-sources-to-the-days-of-service) from them and from the forecasts.
- **Trips affected by an incidence.** `LineServiceDay` marks the trips that run while an incidence of their line lasts, with the highest severity, and then counts by hour the ones that were planned, cancelled, affected and late.
- **Main routes of a line.** A line has many variants: C4 of Madrid has 23. `GtfsStops` chooses the one with most trips in each direction. If the provider does not say the direction, `TripPattern` deduces it from the order of the stops.
- **Simplification of the paths.** `GeometrySimplifier` applies the Douglas-Peucker algorithm to the paths of the lines, so they need fewer points to be drawn.

- **Reliability score.** `Punctuality` adds the hours of the days of a period and calculates the mean of two parts: the trips that arrived on time, and the service that was given. A cancelled trip is lost, and the ones that met an incidence weigh by its severity. It gives no figure if less than half of the trips are known. The rule is in [How the score is calculated](FUNCTIONALITIES.md#how-the-score-is-calculated).
- **Next departures.** `Departures` joins the timetable with what is known now of each trip, and takes the next ones to each destination, because the module does not know the directions of a line.
- **Impact of an incidence.** The part of the lines of its map that it affects, and the part of the day that it covers in the time zone of its map.

What was considered and [left out of version 1.0](FUNCTIONALITIES.md#left-out-of-version-10), such as the probability of an incidence, is explained there.
