# ADR-0004: Strategy for discounts and for choosing seats

Status: accepted · Date: milestone M3

## Context
Promo codes come in kinds (percent, fixed amount, buy N get one free) and more are expected. Customers can also say "give me 3 seats" and expect good ones. Both have several ways to do the same job.

## Options
* (A) `switch` on the promo kind inside `PromoService`; `if` on a flag for seat choice.
* (B) Strategy: `DiscountStrategy` (one method, `discountCents(prices)`) and `SeatSelectionStrategy` (`choose(event, count)`), created from a registry that `App` builds (`DiscountFactory`).

## Decision
(B). A promo code stores a kind name and a value; `PromoService` asks the registry for a strategy and applies it. Seat selection is injected into `BookingService`; `BestAvailableStrategy` is used by default and `CheapestSeatsStrategy` is the second variant.

## Consequences
* A new promo kind is one class and one line in `App` (shown in `ExtensionPointTest`). The existing kinds are not touched.
* Each rule is tested alone with plain lists of prices.
* The value is a `long`, so each factory decides what the number means (percent, cents, N).

Register row: 9. Tests: `DiscountStrategyTest`, `SeatSelectionStrategyTest`, `ExtensionPointTest`.
