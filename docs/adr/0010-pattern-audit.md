# ADR-0010: Pattern audit (checkpoint) - Facade, Command and Mediator rejected

Status: accepted · Date: checkpoint week 7, repeated before v1.0

## Context
The audit asks: for each pattern, would the code be worse without it, and which patterns did we add "because they are on the list"?

## Findings
| Candidate | Looked at | Result |
|---|---|---|
| Facade | A `TicketingFacade` with `book(...)`, `cancel(...)`. | Rejected. Each front end already calls one small interface (`BookingOperations`, `EventOperations`). A facade would copy their methods and add no rule. The `Api` class is an HTTP adapter, not a facade. |
| Command (undo stack) | "Undo last booking". | Rejected. Not required, and cancellation is already a domain operation with a refund. The one undo that matters (a hold) is a Memento (ADR-0003). |
| Mediator | Letting services talk through a hub. | Rejected. The Observer already breaks the direct links, and traffic is one-way (service to listener). |
| Singleton, Visitor | | Rejected in ADR-0008 and ADR-0009. |

We also checked the patterns we kept: each has at least one test that fails if the pattern is removed (see the register).

Things the audit questions and keeps for now: `CheapestSeatsStrategy` is not used by the default wiring (it exists so Strategy has a second real variant and `SeatSelectionStrategyTest` can show the swap); `TextSalesReport` and `HtmlSalesReport` could be merged into one format if nobody needs both. **The team should repeat this audit on its own and record what it really removes or simplifies here**; an audit that changes nothing is weak evidence.

## Decision
Keep the 14 registered patterns, record these rejections, and re-run the audit before every release.

## Consequences
The register stays honest: a pattern is listed only if a test would fail without it.
