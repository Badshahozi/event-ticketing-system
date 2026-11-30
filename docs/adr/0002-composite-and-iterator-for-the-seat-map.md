# ADR-0002: Composite and Iterator for the seat map

Status: accepted · Date: milestone M2

## Context
A venue is a tree: venue, sections (stalls, balcony), rows, seats. We must count free seats at any level, find a seat by id, show the tree, and visit all seats, for venues of different depth.

## Options
* (A) A flat `List<Seat>` with section and row as text fields.
* (B) Nested `List<List<Seat>>` types.
* (C) Composite: `SeatMapNode` implemented by `Seat` (leaf) and `SeatGroup` (composite), plus a lazy depth-first `SeatIterator`.

## Decision
(C). `SeatMapNode` offers `totalSeats`, `count(status)`, `findSeat` and `Iterable<Seat>`. The same call works on a seat, a row or the whole venue. The iterator is lazy, so "best available" can stop at the first row that fits.

## Consequences
* A new level (for example a box with its own seats) is just another `SeatGroup`; no caller changes.
* The web API turns the tree into JSON recursively and the browser draws it recursively.
* Searching by id walks the tree (O(n)); for 200 seats this is irrelevant. A map by id would be the next step for 100 000 seats.

Register rows: 3, 14. Tests: `SeatMapCompositeTest`.
