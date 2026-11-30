# ADR-0005: Bridge and Decorator for notifications

Status: accepted · Date: milestone M3

## Context
The system sends e-tickets, cancellation notes and notices to the organiser. Delivery can be the console (demo), a text file in an outbox folder (what a mail gateway would pick up), or a future e-mail or SMS service. Every letter should say when it was sent.

## Options
* (A) One class per message and channel (3 x N classes).
* (B) Bridge: `TicketMessage` (what is said) holds a `DeliveryChannel` (how it travels). Decorator: `TimestampedChannel` wraps any channel.

## Decision
(B). Messages and channels vary independently. `NotificationListener` (an Observer) builds the right message and sends it; it knows no channel. The timestamp is a decorator, so it works for every present and future channel.

## Consequences
* A new channel is one class implementing `DeliveryChannel`; a new message is one subclass of `TicketMessage`.
* Decorators can be stacked (tested), which also shows the cost: the order matters if more decorators are added.
* The outbox channel sanitises the recipient name, so a name can never become a file path.

Register rows: 6, 7, 10. Tests: `BridgeDecoratorTest`, `ObserverTest`, `AdapterAndOutboxTest`.
