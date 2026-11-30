# ADR-0007: State for the booking lifecycle

Status: accepted · Date: milestone M3

## Context
A booking is held, paid, cancelled or expired. Paying twice, cancelling an expired booking, or expiring a paid one must be refused with a useful message.

## Options
* (A) A status string and `if` checks in `BookingService`.
* (B) An enum `BookingState` whose constants implement `pay()`, `cancel()`, `expire()`: each returns the next state or refuses.

## Decision
(B), using enum constants with bodies. The rules fit in one table of 4 states x 3 actions. `BookingService` calls `booking.state().pay()` first, which refuses at once, before any money moves.

## Consequences
* The allowed transitions are in one file and tested without a service (`BookingStateTest`).
* A fifth state (for example `REFUND_PENDING`) is one more constant; the compiler shows every `switch` that needs updating.
* We did not make a class per state: the states hold no data, so enum constants are enough.

Register row: 11. Tests: `BookingStateTest`, `BookingFlowTest`.
