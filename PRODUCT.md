# Product

<!-- impeccable:product-schema 1 -->

## Platform

web

## Users

All riders are ordinary users of metro, bus and rail: no technical background, any age and ability, mostly on a phone, on the move or on a platform with poor connectivity.

- **Subscribed rider (most common, primary):** has an account and alerts for specific lines, weekdays and time windows. Most riders are expected to create an account to get alerts. The alerts are meant to reach them automatically by email, so they do not have to search; browsing remains available at any time.
- **Network operator / admin (second most common):** publishes and edits incidences, and manages maps and lines.
- **Casual rider without an account (third):** looks up the state of lines and public statistics before or during a trip, with no sign-in. The product should invite them to create an account to get alerts, but must not require it to look things up.

## Product Purpose

TrainFyre reports the live state of public transport networks (metro, bus, rail) through one common model of map, line and incidence, so that any city or operator can be represented the same way. Success: a rider learns in seconds whether their lines are affected, gets warned without searching if they subscribed, and an operator can publish an incidence without friction.

## Positioning

A global standard for network status: a single normalized model (provider, map, line, incidence) that is not tied to one operator or city, plus alerts personalized by line, weekday and time window.

## Operating Context

- Single-page React app served by a Spring Boot backend (HTTPS); REST API under `/api/v2` (incidences, users, avatars, maps, lines, statistics).
- Roles: anonymous visitor, authenticated user, ADMIN. Authorization is enforced by the backend; the UI only hides what a role cannot do.
- Maps and lines carry an external id and a provider. Incidences reference them by those external ids. The maps of EMT Madrid, Metro de Madrid and the *Cercanías* networks of Renfe in all Spain, and the incidences of EMT Madrid and Renfe, are real and imported from their public GTFS sources.
- Mobile use is the main real-world scenario; desktop is equally supported.

## Capabilities and Constraints

- Today: status of the network on a geographic map (or a schematic diagram when a map has no paths), browse and filter incidences, incidence detail, statistics per line and per map, stops, running trains and next departures of a line, punctuality and reliability score of a line or a map, impact of an incidence, accounts, how the followed lines were last week, avatar, alert subscriptions, administration of incidences, maps and lines, and state of the data sources for administrators. The statistics are **public for everyone, including anonymous and unsubscribed visitors**. In the user administration page an admin can only create accounts: just the owner can read or change one.
- Alerts: delivered by email. An account confirms its address with a link (24 h, or the account is deleted); from then on, when an incidence is published or really changes and it overlaps one of its alerts (line, weekday and time window in the alert's zone, before the alert expires, and not yet over), the rider gets one email per change. Unconfirmed accounts get no alerts. There are no push or in-app notifications.
- Limits of the data: only Renfe publishes where its trains are, so EMT Madrid and Metro de Madrid have no punctuality and no score. What cannot be known is not shown.
- Left out of version 1.0: alerts by impact, probability of an incidence and configuration of the score (`docs/FUNCTIONALITIES.md`).
- UI language is Spanish today; the product must become translatable, so copy should not be hard-wired into layout decisions.
- Stack of the interface: React Router, CSS Modules with CSS variable tokens, MapLibre for the geographic map and hand-built SVG for the schematic diagram.

## Brand Commitments

- The name **TrainFyre** is fixed.
- The current look is only a starting point; the visual identity may change freely. The goal is a recognizable brand of its own, like the best product companies.

## Evidence on Hand

- Real API with the real maps and incidences of the operators; no user research, testimonials or usage metrics exist. None may be invented.

## Product Principles

1. Built for everyday riders, not experts: plain language, no jargon, usable without a manual. Public lookup works without an account, but the account and its alerts are the main path.
2. Status first: the answer to "is my line OK?" is visible without navigation or reading.
3. Line identity is never carried by color alone.
4. Works the same for any provider, city and transport type; nothing is specific to one operator.
5. Mobile and low-bandwidth are the baseline, not an adaptation.
6. Maintainable by one author: few dependencies, clear structure.

## Accessibility & Inclusion

WCAG 2.2 AA: full keyboard use, screen readers, sufficient contrast, reduced motion respected, and no information conveyed only by color. Future multi-language support (including right-to-left) should not require restructuring components.
