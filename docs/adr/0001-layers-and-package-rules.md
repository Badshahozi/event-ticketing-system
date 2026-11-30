# ADR-0001: Four layers with dependencies pointing inward

Status: accepted · Date: milestone M1

## Context
The system has a web site, a console menu, business rules and storage. If they know each other freely, a change in the web code can break the rules, and tests need a browser or a disk.

## Options
* (A) One package, organised by feature.
* (B) Layers `domain`, `service`, `infra`, `ui`/`web`, with rules checked by a test.

## Decision
(B). `domain` knows nothing else; `service` knows only `domain`; `infra` implements service interfaces (`Repository`, `PaymentPort`, `DeliveryChannel`); `ui` and `web` call services only. `App` is the only class that sees all of them. `ArchitectureTest` (ArchUnit) fails the build if an arrow points the wrong way, and also if a service names `FileRepository` or `InMemoryRepository`.

## Consequences
* Services are tested with in-memory repositories and a moving clock, no database, no browser.
* A new front end (for example a mobile client) only needs a new package that calls the services.
* Some classes are small interfaces (`BookingOperations`) that exist only to draw the line; this is the price.

Register rows: 4, 15. Test: `ArchitectureTest`.
