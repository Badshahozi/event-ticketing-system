# ADR-0003: Memento for holding and releasing seats

Status: accepted · Date: milestone M4

## Context
A customer holds several seats for ten minutes. The hold can end three ways: payment (seats become sold), cancellation or timeout (seats must be exactly as before), or a failure while holding (the second of three seats is already taken; the first must be given back).

## Options
* (A) Set seats back to `AVAILABLE` by hand in each place.
* (B) Command with an `undo()` that reverses each step.
* (C) Memento: `Seat.save()` makes an opaque snapshot, `Hold` keeps one per seat, `Hold.release(map)` restores them.

## Decision
(C). A seat's undoable state is two fields (status and holder); a snapshot is smaller and cannot drift from the real rules. `Hold.place` is all-or-nothing: if one seat fails, the seats already taken are restored from their mementos before the exception is rethrown.

## Consequences
* Release is one call in three places (cancel, expiry, event cancelled) and always gives the exact earlier state.
* The memento is serialised with the booking, so a restart does not lose the ability to release (`StorageSwapTest.expiredHoldsAreAlsoReleasedInTheFiles`).
* Only holds are undoable; there is no general undo (see ADR-0010, Command rejected).

Register row: 8. Tests: `SeatHoldMementoTest`, `BookingFlowTest`.
