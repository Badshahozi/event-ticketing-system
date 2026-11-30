# ADR-0009: Visitor is rejected for reports over the seat map

Status: accepted · Date: pattern audit

## Context
Reports need numbers from the seat map (sold, held, free) and from bookings. The seat map is a Composite, and Visitor is the textbook partner of a Composite for "operations over a structure".

## Options
* (A) `SeatMapNode.accept(SeatVisitor)` with one visitor per report.
* (B) Iterate the seats (`Iterable<Seat>`) and let `SalesReport` (Template Method) format the numbers.

## Decision
(B). There are only two node types (`Seat`, `SeatGroup`) and they will not grow, and every report needs only the seat status, which `count(status)` already gives. Visitor's strength (adding operations without editing the nodes, with double dispatch) costs an `accept` method on every node and a visitor interface that would have one implementor per report format.

## Consequences
* Less code: no visitor interface, no `accept` methods.
* If the node types start to grow (for example `Table`, `Box`, `StandingArea`) with different rules, we should revisit this: `SalesReport` would then need a `switch` on node types, which is the smell Visitor solves.

Register: rejected patterns. Tests that show the chosen alternative: `ReportTemplateTest`, `SeatMapCompositeTest`.
