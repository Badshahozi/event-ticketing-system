# Pattern register

Lecture numbers follow the course table (L3 Factory Method ... L14 Repository). Every row has at least one test class that proves the pattern is used and works. `scripts/check-deliverables.sh` checks that every class named here exists.

| # | Pattern (category) | Lecture | Problem in the project | Key classes | Tests | Alternative considered |
|---|---|---|---|---|---|---|
| 1 | Factory Method (Creational) | L3 | Each venue has its own seat layout, and a layout must always be checked (unique ids, at least one seat). | `VenueFactory`, `HallVenueFactory`, `TheatreVenueFactory`, `ArenaVenueFactory` | `VenueFactoryTest` | A `switch` on a layout name inside `EventService`: every new layout would edit that class. |
| 2 | Builder (Creational) | L9 | An event has ten fields with rules between them (sales close before start, price not negative). | `Event`, `Event.Builder` | `EventBuilderTest` | A constructor with ten parameters: easy to swap two values and no place to validate. |
| 3 | Composite (Structural) | L10 | A seat map is a tree (venue, section, row, seat); counting and finding must work at every level the same way. | `SeatMapNode`, `SeatGroup`, `Seat` | `SeatMapCompositeTest` | Nested lists with type checks in every method: each new level would break callers. |
| 4 | Proxy (Structural) | L11 | Every front end must obey the same permission rules; a check forgotten in one place is a security hole. | `SecuredEventService`, `SecuredBookingService`, `SecuredTicketService`, `SecuredPromoService`, `SecuredReportService`, `SessionContext` | `ProxyTest`, `ApiTest` | `if (role == ...)` inside the real services: mixes rules with business logic and is hard to test alone. |
| 5 | Adapter (Structural) | L4 | The payment library has a different API (euros as `double`, answers as text, throws on errors). | `PaymentPort`, `GatewayPaymentAdapter`, `LegacyPaymentGateway` | `AdapterAndOutboxTest`, `ExtensionPointTest` | Calling the gateway directly from `BookingService`: ties the domain to one vendor. |
| 6 | Decorator (Structural) | L4 | Every letter must say when it was sent, for every channel. | `DeliveryChannel`, `TimestampedChannel` | `BridgeDecoratorTest` | A timestamp copied into each channel and each message: duplicated in 6 places. |
| 7 | Bridge (Structural) | L11 | Three kinds of message (e-ticket, cancellation, organiser notice) times several channels (console, outbox file, new ones). | `TicketMessage`, `ETicketMessage`, `CancellationMessage`, `OrganizerNoticeMessage`, `DeliveryChannel`, `ConsoleChannel`, `OutboxChannel` | `BridgeDecoratorTest`, `ExtensionPointTest` | One class per message and channel pair (3 x N classes). |
| 8 | Memento (Behavioral) | L13 | A hold must be undone exactly (cancel, timeout, or a failed hold of several seats). | `Seat.Memento`, `Hold` | `SeatHoldMementoTest`, `BookingFlowTest` | Storing "what to do to undo" (Command): the seat is simple state, a snapshot is simpler and cannot drift. |
| 9 | Strategy (Behavioral) | L8 | Discount rules grow (percent, fixed, buy N get one free); seat choice has more than one way. | `DiscountStrategy`, `PercentDiscount`, `FixedDiscount`, `BuyNGetOneFreeDiscount`, `DiscountFactory`, `SeatSelectionStrategy`, `BestAvailableStrategy`, `CheapestSeatsStrategy` | `DiscountStrategyTest`, `SeatSelectionStrategyTest`, `ExtensionPointTest` | An enum with a `switch`: every kind edits the same method. |
| 10 | Observer (Behavioral) | L5 | After a payment or cancellation several things must happen (letters, audit log, refunds) and the services must not know them. | `EventPublisher`, `TixEventListener`, `NotificationListener`, `AuditLogListener`, `CancelEventBookingsListener` | `ObserverTest`, `BookingFlowTest` | Calling each helper from `BookingService`: it would depend on all of them. |
| 11 | State (Behavioral) | L8 | A booking is held, paid, cancelled or expired, and what it may do depends on that. | `BookingState`, `Booking` | `BookingStateTest`, `BookingFlowTest` | A status string checked in many places (the typical "smell" of lecture 8). |
| 12 | Chain of Responsibility (Behavioral) | L12 | Booking rules (on sale, count, seats exist, open holds, seats free) must run in order and each can refuse. | `BookingCheck`, `EventOnSaleCheck`, `SeatCountCheck`, `SeatExistsCheck`, `OpenHoldsCheck`, `SeatFreeCheck`, `BookingRequest` | `BookingChecksTest`, `ExtensionPointTest` | One long `if` list in `BookingService.hold`: no way to add a rule without editing it. |
| 13 | Template Method (Behavioral) | L6 | Three report formats share the same steps (begin, header, rows, footer, end). | `SalesReport`, `CsvSalesReport`, `TextSalesReport`, `HtmlSalesReport` | `ReportTemplateTest`, `ExtensionPointTest` | Three copy-pasted methods that drift apart. |
| 14 | Iterator (Behavioral) | L6 | Code must visit every seat of the tree without knowing its depth. | `SeatIterator`, `SeatMapNode` (`Iterable<Seat>`) | `SeatMapCompositeTest` | Callers writing their own recursion: duplicated and easy to get wrong. |
| 15 | Repository (Architecture) | L14 | Services must not know how data is stored; a second implementation must be a drop-in. | `Repository`, `InMemoryRepository`, `FileRepository`, `FileAccountStore`, `AccountStore` | `RepositoryContractTest`, `StorageSwapTest` | Services reading files directly: no way to test without disk. |

Categories: **Creational 2** (rows 1-2), **Structural 5** (rows 3-7), **Behavioral 7** (rows 8-14) and one architecture pattern.

## Combinations (Lecture 7)

| Combination | How the patterns work together | Test |
|---|---|---|
| **Composite + Iterator + Memento** (seat map and hold) | The seat map is a Composite; the Iterator walks all seats; `Hold` takes a Memento of each seat before holding it, so a hold of many seats is all-or-nothing and release restores the exact earlier state. | `SeatHoldMementoTest`, `SeatMapCompositeTest` |
| **Bridge + Decorator + Observer** (letters) | An Observer reacts to "paid" or "cancelled"; it builds a message (Bridge abstraction) and sends it through a channel (Bridge implementor) that a Decorator wraps with the time. | `ObserverTest`, `BridgeDecoratorTest` |
| **State + Memento** (booking lifecycle) | `BookingState` decides if cancel or expire is allowed; when it is, the `Hold` memento puts the seats back. | `BookingStateTest`, `BookingFlowTest` |

## Rejected patterns

| Pattern | Reason (short) | ADR |
|---|---|---|
| **Singleton** | Services are created once in `App` and passed in. A hidden global would make tests share state and break the composition-root rule. | [ADR-0008](adr/0008-reject-singleton.md) |
| **Visitor** | Reports over the seat map only need to read seats; Iterator plus Template Method is simpler and adding a report does not need double dispatch. | [ADR-0009](adr/0009-reject-visitor.md) |
| **Facade** | The services already have small interfaces; a facade over them would be a pass-through class with no rule of its own. | [ADR-0010](adr/0010-pattern-audit.md) |
| **Command (undo stack)** | No requirement for a general undo; the only history is the hold, which Memento solves with less code. | [ADR-0010](adr/0010-pattern-audit.md) |
| **Mediator** | Observer already decouples the services; only one-way notifications exist, no two-way colleagues. | [ADR-0010](adr/0010-pattern-audit.md) |

## Integration challenges

* **Extension point:** `ExtensionPointTest` adds a payment type, a promo kind, a report format, a venue layout, a delivery channel and a booking rule with new classes only.
* **Undo / history:** `SeatHoldMementoTest.releaseRestoresTheSeatsExactly` and `BookingFlowTest.cancellingAPaidBookingRefundsItVoidsTicketsAndFreesTheSeats` show that the state returns exactly.
