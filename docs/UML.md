# UML (Mermaid)

Open this file in VS Code with the *Markdown Mermaid* extension, or on GitHub.

## Seat map: Composite and Iterator

```mermaid
classDiagram
  class SeatMapNode {
    <<interface>>
    +id() String
    +name() String
    +totalSeats() int
    +count(SeatStatus) int
    +findSeat(String) Optional~Seat~
    +iterator() Iterator~Seat~
  }
  class Seat {
    -SeatCategory category
    -SeatStatus status
    -String holder
    +hold(bookingId)
    +sell(bookingId)
    +save() Memento
    +restore(Memento)
  }
  class SeatGroup {
    +add(SeatMapNode)
    +children() List
    +rows() List~SeatGroup~
  }
  class SeatIterator
  SeatMapNode <|.. Seat
  SeatMapNode <|.. SeatGroup
  SeatGroup o-- "*" SeatMapNode : children
  SeatGroup ..> SeatIterator : creates
```

## Hold: Memento (caretaker is Hold)

```mermaid
classDiagram
  class Seat { +save() Memento  +restore(Memento) }
  class Memento { -status  -holder }
  class Hold {
    -Map~String,Memento~ before
    +place(bookingId, seats, expiresAt)$ Hold
    +expired(now) boolean
    +release(SeatMapNode map)
  }
  class Booking { -Hold hold  -BookingState state }
  Seat ..> Memento : creates
  Hold o-- Memento
  Booking o-- Hold
```

## Booking lifecycle: State

```mermaid
stateDiagram-v2
  [*] --> HELD : hold seats
  HELD --> PAID : pay
  HELD --> CANCELLED : cancel
  HELD --> EXPIRED : timeout
  PAID --> CANCELLED : cancel (refund)
  CANCELLED --> [*]
  EXPIRED --> [*]
```

## Letters: Bridge, Decorator and Observer

```mermaid
classDiagram
  class TicketMessage { <<abstract>>  #DeliveryChannel channel  +subject()  +body()  +sendTo(recipient) }
  class ETicketMessage
  class CancellationMessage
  class OrganizerNoticeMessage
  class DeliveryChannel { <<interface>>  +deliver(recipient, subject, body) }
  class ConsoleChannel
  class OutboxChannel
  class TimestampedChannel { -DeliveryChannel inner }
  class NotificationListener { +on(TixEvent) }
  class EventPublisher { +subscribe(listener)  +publish(TixEvent) }
  TicketMessage <|-- ETicketMessage
  TicketMessage <|-- CancellationMessage
  TicketMessage <|-- OrganizerNoticeMessage
  TicketMessage o-- DeliveryChannel
  DeliveryChannel <|.. ConsoleChannel
  DeliveryChannel <|.. OutboxChannel
  DeliveryChannel <|.. TimestampedChannel
  TimestampedChannel o-- DeliveryChannel : wraps
  EventPublisher o-- NotificationListener
  NotificationListener ..> TicketMessage : builds
```

## Booking rules: Chain of Responsibility, and Strategy

```mermaid
classDiagram
  class BookingCheck { <<abstract>>  -next  +then(BookingCheck)  +check(BookingRequest)  #verify(BookingRequest) }
  BookingCheck <|-- EventOnSaleCheck
  BookingCheck <|-- SeatCountCheck
  BookingCheck <|-- SeatExistsCheck
  BookingCheck <|-- OpenHoldsCheck
  BookingCheck <|-- SeatFreeCheck
  class DiscountStrategy { <<interface>>  +discountCents(prices) }
  DiscountStrategy <|.. PercentDiscount
  DiscountStrategy <|.. FixedDiscount
  DiscountStrategy <|.. BuyNGetOneFreeDiscount
  class SeatSelectionStrategy { <<interface>>  +choose(event, count) }
  SeatSelectionStrategy <|.. BestAvailableStrategy
  SeatSelectionStrategy <|.. CheapestSeatsStrategy
  class BookingService
  BookingService o-- BookingCheck
  BookingService o-- SeatSelectionStrategy
  BookingService ..> DiscountStrategy : via PromoService
```

## Proxy and Repository

```mermaid
classDiagram
  class BookingOperations { <<interface>> }
  class BookingService
  class SecuredBookingService { -SessionContext session }
  BookingOperations <|.. BookingService
  BookingOperations <|.. SecuredBookingService
  SecuredBookingService o-- BookingOperations : real
  class Repository~T~ { <<interface>>  +save  +findById  +findAll  +delete }
  Repository <|.. InMemoryRepository
  Repository <|.. FileRepository
  BookingService o-- Repository
```

## Reports: Template Method and Adapter

```mermaid
classDiagram
  class SalesReport { <<abstract>>  +render(summary, rows) final  #begin  #header  #row  #footer  #end }
  SalesReport <|-- CsvSalesReport
  SalesReport <|-- TextSalesReport
  SalesReport <|-- HtmlSalesReport
  class PaymentPort { <<interface>>  +charge  +refund }
  class GatewayPaymentAdapter
  class LegacyPaymentGateway { +makePayment(String, double, String) String }
  PaymentPort <|.. GatewayPaymentAdapter
  GatewayPaymentAdapter o-- LegacyPaymentGateway
```
