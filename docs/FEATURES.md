# Features of version 0.2

This document describes what TrainFyre version 0.2 offers, organized by type of user. The user interface is written in Spanish and uses browser routes (for example `/incidencias`).

The roles are:

- **Visitor**: a person who has not signed in.
- **Registered user**: a person with an account and the `USER` role.
- **Administrator**: a person with the `ADMIN` role.

## Visitor

### Home page

The home page (`/`) shows the current status of a selected transport map. It displays available line paths on a geographic map, with line and incidence panels grouped by current status and severity. Visitors can choose a map, select a line or incidence, and show it on the map. The map and incidence information are public.

![Home page](images/01-home.png)

### Browsing incidences

The incidence list (`/incidencias`) is public. It shows the current incidences and can also show the history, with the ones that have already ended. The imported incidences come from EMT Madrid and Renfe, and the administrators can publish others. The list includes the incidence name, affected map and lines, severity, duration or expected delay, and date. When an incidence affects many lines, it shows the first ones and how many are left.

The history goes back about a week: an incidence is deleted 8 days after it ends, once it is in the statistics and its provider no longer publishes it.

![Incidence list](images/02-incidencias-lista.png)

The list can be filtered by:

- free text,
- map,
- line,
- severity,
- cause,
- a date range.

![Filters of the incidence list](images/03-incidencias-filtros.png)

The table shows 10 incidences per page. It can be reloaded with the *Actualizar* button.

Selecting an incidence opens its detail page (`/incidencias/<id>`), which shows its description, severity, cause, date, duration and affected map and lines. With more than 24 lines, a button shows the rest.

![Incidence detail](images/04-incidencia-detalle.png)

### Statistics

The statistics page (`/estadisticas`) is public. It shows statistics for a map or one of its lines by day, week, month or year. The page includes a summary of when incidences start and why they occur, an evolution over earlier periods, and a ranking of affected lines.

![Statistics](images/15-estadisticas.png)

### Registration and sign in

- **Registration** (`/registro`): the visitor enters an email address and a password between 12 and 128 characters, then repeats the password. TrainFyre sends a confirmation link and signs the user in after registration. The email must be confirmed to receive alerts. A new account is removed if its email is not confirmed within 24 hours.

![Registration](images/05-registro.png)

- **Sign in** (`/acceso`): the user enters an email address and password. The access token expires after 15 minutes.

![Sign in](images/06-acceso.png)

## Registered user

### My account

The account page (`/cuenta`) lets the user:

- change the email address or password,
- confirm a new email address,
- delete the account,
- see the account type and confirmation status.

Until a changed email address is confirmed, alerts continue to go to the current address. An unconfirmed account can request another confirmation link.

![Account page: access data and profile picture](images/07a-cuenta.png)

![Account page: alert subscriptions](images/07b-cuenta.png)

### Profile picture

From the account page the user can upload or delete a profile picture, in PNG, JPEG or WebP format and of up to 2 MB. The picture is displayed in the site header.

### Email alerts

From the account page the user can create, edit and delete alert subscriptions. A subscription defines:

- the lines of interest,
- a daily time window and time zone,
- the days of the week,
- an expiration date.

When a confirmed user's subscription matches the lines and time of a new or changed incidence, TrainFyre sends an email to the account address, once for each real change of the incidence. The email includes the incidence details, with the dates in the time zone of the map, and links to the incidence and account pages. If the operator has not said when the incidence ends, the email says that there is no planned end.

## Administrator

An administrator has the visitor and registered-user features and, in addition, can:

- **Publish incidences** (`/incidencias/nueva`), including their name, description, affected map and lines, date, duration, severity and cause.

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

## Error pages

Unknown routes show a *not found* page. Unexpected errors show an error page with an option to reload.

![Not found page](images/13-no-encontrada.png)

## Mobile layout

The interface adapts to narrow screens.

![Incidence list on a mobile-width screen](images/14-movil.png)

## Features not available in this version

When the operator has not said when an incidence ends, the web shows the end that the application calculates, about two hours ahead, without saying that it is an estimation. The emails do say it ([#97](https://github.com/codeurjc-students/2026-TrainFyre/issues/97)).

Renfe publishes the incidences of every *Cercanías* network of Spain and all of them are listed, but only the map of Madrid is imported, so the others show the number of their network instead of its name. Metro de Madrid network maps and lines are imported from GTFS static data, but Metro de Madrid incidence ingestion is not implemented. Uploading a map diagram or logos for a map and its lines is also not available. See [Detailed functionalities](FUNCTIONALITIES.md) for the status of every functionality.
