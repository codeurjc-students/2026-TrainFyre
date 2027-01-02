# Features

This document describes what TrainFyre offers, organized by type of user. What is marked *(1.0.0)* is in the `main` branch and is published with that version; the rest is in version 0.2. The user interface is written in Spanish and uses browser routes (for example `/incidencias`).

The roles are:

- **Visitor**: a person who has not signed in.
- **Registered user**: a person with an account and the `USER` role.
- **Administrator**: a person with the `ADMIN` role.

## Visitor

### Home page

The home page (`/`) shows the current status of a selected transport map. It displays available line paths on a geographic map, with line and incidence panels grouped by current status and severity. A line with several incidences shows the most serious one and how many more it has. Visitors can choose a map, select a line or incidence, and show it on the map. The map and incidence information are public. A page left open refreshes by itself every few minutes and when the user comes back to it. If the browser cannot draw the map, the diagram of the network takes its place.

![Home page](images/01-home.png)

Choosing a line opens its view *(1.0.0)*, whose address can be shared:

- its stops in order, for the direction that the visitor chooses, with the lines to change to,
- the trains that are running, in the list and on the map, with how late they are,
- the next departures of the stop that is opened, with what is known about each one: its delay, on time, cancelled, only the timetable, or not confirmed.

The trains and the departures are asked again every 20 seconds while the page is visible. Only Renfe publishes where its trains are. Metro de Madrid has no departures, because the calendar of its timetable is over.

![A line with its stops and its trains](images/26-linea.png)

### Browsing incidences

The incidence list (`/incidencias`) is public. It shows the current incidences and can also show the history, with the ones that have already ended. The imported incidences come from EMT Madrid and Renfe, and the administrators can publish others. The list includes the incidence name, affected map and lines, severity, and since and until when. The times are in the time zone of the map, and the page says which one it is if the device is in another. When the operator has not said when an incidence ends, it says *Sin fecha de fin prevista*. When an incidence affects many lines, it shows the first ones and how many are left.

The history goes back about a week: an incidence is deleted 8 days after it ends, once it is in the statistics and its provider no longer publishes it.

![Incidence list](images/02-incidencias-lista.png)

The list can be filtered by:

- free text, without minding the accents, or the code of a line,
- map,
- line,
- severity,
- cause,
- a date range.

![Filters of the incidence list](images/03-incidencias-filtros.png)

The table shows 10 incidences per page. It can be reloaded with the *Actualizar* button.

Selecting an incidence opens its detail page (`/incidencias/<id>`), which shows its whole description, with the links of the provider, severity, cause, since and until when, and affected map and lines. With more than 24 lines, a button shows the rest. Going back leads to where it was opened, with the same filters and page.

![Incidence detail](images/04-incidencia-detalle.png)

The detail also says the impact of the incidence *(1.0.0)*: which part of the lines of its map it affects, and which part of today it lasts. An informational one does not have it, because it does not affect the service, and one without an announced end only says the part of the map.

![Impact of an incidence](images/28-impacto.png)

### Statistics

The statistics page (`/estadisticas`) is public. It shows statistics for a map or one of its lines by day, week, month or year, and opens on the last day that has data. A period has statistics when it is over. The page includes a summary of when incidences start and why they occur, an evolution over earlier periods, and a ranking of affected lines. It only draws conclusions when there are enough incidences.

![Statistics](images/15-estadisticas.png)

The *Fiabilidad* view *(1.0.0)* gives each map and each line a score from 0 to 100, with the two parts that it comes from, how late the trains arrived and at which hours. The ranking of lines can also be sorted by it, with the least reliable first. [How the score is calculated](FUNCTIONALITIES.md#how-the-score-is-calculated) explains the rule. If less than half of the trains are known, or the operator does not publish how its vehicles arrive, there is no score and the page says it.

![Reliability of a map](images/27-fiabilidad.png)

### Registration and sign in

- **Registration** (`/registro`): the visitor enters an email address and a password between 12 and 128 characters, then repeats the password. TrainFyre sends a confirmation link and signs the user in after registration. The email must be confirmed to receive alerts. A new account is removed if its email is not confirmed within 24 hours.

![Registration](images/05-registro.png)

- **Sign in** (`/acceso`): the user enters an email address and password. The session lasts while the page is used, up to 12 hours, and ends after 15 minutes without the page open. After signing in, the user goes back to the page they came from.

![Sign in](images/06-acceso.png)

- **Forgotten password** (`/recuperar-contrasena`): the visitor writes their address and receives a link to choose another password, valid for 30 minutes and only once. The page does not tell whether the address has an account.

After too many attempts to sign in, or too many emails asked for, the page says how long to wait.

### Privacy policy and legal notice

They are public (`/privacidad` and `/aviso-legal`) and linked from the footer of every page. The privacy policy says which data is stored, for what, for how long, with which providers, and how to delete it.

![Privacy policy](images/08-privacidad.png)

### Boxes for other webs

Any web can show TrainFyre inside one of its pages. The page `/insertar`, linked from the footer, from the view of each line and from the statistics, is a guide in three steps: choose the map or the line, the box and the colours, copy the code and paste it. The box is seen beside the steps as it will be in the other web.

![Guide to put a box in another web](images/31-insertar.png)

The box with the **state** (`/insertar/estado`) says how a line or a map is running now, with its most serious incidences and how many more there are. It renews itself, follows the light or dark theme of the reader unless the web fixes one, and its links open TrainFyre in another tab.

The one with the **incidences** (`/insertar/incidencias`) says what happened in the last week or month that is over, which the web chooses: which days had incidences, the most repeated cause and how long the line was affected or, in a map, how many lines. If there is no data of some days, it says so.

Three more are of the same periods:

- The **summary** (`/insertar/resumen`): the reliability score, how many arrived on time or were cancelled, and the incidences. Without a score, the incidences and the days that had them.
- The **punctuality** (`/insertar/puntualidad`): how many arrived on time and how late the others were. The guide offers it only if that is known.
- The **comparison** (`/insertar/comparativa`): the five lines of a map that did worst, by their score or, if none has one, by their incidences.

![The five boxes with sample figures, and the summary of a map without a score in dark](images/32-recuadros.png)

### Shared links and search engines

Each public page has its own title, description and preview when it is shared, and each incidence has the ones of its notice. The private pages and the incidences, which are deleted after a few days, ask the search engines to leave them out.

## Registered user

### My account

The account page (`/cuenta`) lets the user:

- change the email address or password, which asks for the current password,
- confirm a new email address,
- delete the account, with its alerts and its profile picture,
- see the account type and confirmation status.

Until a changed email address is confirmed, alerts continue to go to the current address. An unconfirmed account can request another confirmation link.

![Account page: access data and profile picture](images/07a-cuenta.png)

![Account page: alert subscriptions](images/07b-cuenta.png)

### Your week

The account of a user with alerts begins with *Tu semana* *(1.0.0)*: how the lines of those alerts were last week, from Monday to Sunday. Each line has its score, the reason in one sentence and a button to its statistics, with the least reliable first. A line without a score says why. The capture uses a sample account and the data of a single day.

![How the followed lines were last week](images/29-tu-semana.png)

### Profile picture

From the account page the user can upload or delete a profile picture, in PNG, JPEG or WebP format and of up to 2 MB. The picture is displayed in the site header.

### Email alerts

From the account page the user can create, edit and delete alert subscriptions. A subscription defines:

- the lines of interest,
- a daily time window and time zone,
- the days of the week,
- an expiration date, which is a month later if the user does not choose another. An alert that has expired is deleted.

The lines are searched by their code or name. A window starts and ends on the same day, so the form explains how to cover a night with two alerts.

When a confirmed user's subscription matches the lines and time of a new or changed incidence, TrainFyre sends an email to the account address, once for each real change of the incidence. The email includes the incidence details, with the dates in the time zone of the map, and links to the incidence and account pages. If the operator has not said when the incidence ends, the email says that there is no planned end.

## Administrator

An administrator has the visitor and registered-user features and, in addition, can:

- **Publish incidences** (`/incidencias/nueva`), including their name, description, affected map and lines, start, end, severity and cause.

![Administrator: incidence list](images/09-admin-lista.png)

![Administrator: new incidence](images/10-admin-incidencia-nueva.png)

- **Edit incidences** (`/incidencias/<id>/editar`) and **delete incidences** from their detail page.

![Administrator: incidence detail with edit and delete](images/11-admin-incidencia-detalle.png)

- **Manage maps and lines** (`/admin/mapas`): create, edit and delete maps; add, edit and delete their lines.

![Administrator: maps](images/16-admin-mapas.png)

![Administrator: a map and its lines](images/17-admin-mapa-lineas.png)

- **Open the user administration page** (`/admin/usuarios`): create a new user account, which has the `USER` role, or search for an account by UUID. Only the owner of an account can read, change or delete it, so an administrator cannot open the accounts of others yet.
- **Manage profile pictures** through the REST API; the backend allows the owner or an administrator to access an avatar.

![User administration](images/12-admin-usuarios.png)

- **Check the data sources** (`/admin/fuentes`) *(1.0.0)*: for each thing that a provider publishes, whether it is up to date, should be reviewed or is failing, when it was read and what is wrong. A timetable should be reviewed if it is incomplete, is over or ends in less than 7 days.

![State of the data sources](images/30-admin-fuentes.png)

## Error pages

Unknown routes show a *not found* page. Unexpected errors show an error page with an option to reload.

![Not found page](images/13-no-encontrada.png)

## Mobile layout

The interface adapts to narrow screens.

![Incidence list on a mobile-width screen](images/14-movil.png)

## Features not available in this version

Metro de Madrid network maps and lines are imported from GTFS static data, but its incidences are not, because it does not publish them in real time as open data. Uploading a map diagram or logos for a map and its lines is also not available. See [Detailed functionalities](FUNCTIONALITIES.md) for the status of every functionality.
