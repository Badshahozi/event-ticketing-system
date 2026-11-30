# Defence preparation

The brief (section 12): you may use AI to explain and to review, but **you may not submit code you cannot explain**, and every pattern in the register must be explainable without the tool, including why the alternative was worse. If an AI assistant helped to write or draft parts of this project, say so openly in the README and in your reflection, and ask your teacher how the course wants it declared. Then make the code yours: read each class, run each test, change something and see it fail.

## 15-minute demo script (main use case and extension point)

1. `bash scripts/run-web.sh`, open the site. Sign in as `admin`, show the three events.
2. Sign up as a customer (second browser window). Open *Spring Jazz Night*, click two seats; point at the legend (free, held, sold, selected).
3. **Hold**: the countdown starts. In the admin window refresh the event: the seats show as held.
4. Apply `WELCOME10` (Strategy). Pay with the *declined* card (error, hold stays), then with the Visa (Adapter).
5. **My tickets**: two codes. Look at `data/outbox` (Bridge + Decorator: a letter file with a time).
6. As admin approve a staff account (sign up as staff first). Gate check-in: scan the code, scan it again ("already used").
7. Cancel the paid booking: refund letter, tickets voided, seats free again (Memento, State).
8. Extension point: open `ExtensionPointTest`, show a new payment type, a new promo kind and a new report format that needed only new classes.

## Three patterns to explain (problem, diagram, why not the alternative)

* **Memento** (`Seat.Memento`, `Hold`): hold three seats where the third is taken; why the first two are restored; why not "set AVAILABLE by hand".
* **Composite + Iterator** (`SeatMapNode`, `SeatGroup`, `Seat`, `SeatIterator`): one call counts a row or the whole venue; how the JSON tree and the browser reuse it.
* **Strategy** (`DiscountStrategy`): buy 3 get 1 free in 12 lines; add a new kind in the live change request.

Be ready for the others too: Factory Method, Builder, Proxy, Adapter, Decorator, Bridge, Observer, State, Chain of Responsibility, Template Method, Repository, and the five rejected patterns.

## Likely questions

| Question | Short answer |
|---|---|
| Why Composite and not a list of seats? | The map is a tree and the same calls (count, find, iterate) must work on every level (ADR-0002). |
| Why Memento and not Command for undo? | Only the seat state must come back; a snapshot cannot drift from the rules. Command would need a reverse step for each action (ADR-0003). |
| Where is the Open/Closed principle visible? | `ExtensionPointTest`: six new variants, zero edited classes; only `App` chooses. |
| What happens when the hold expires? | `expireHolds()` runs before each service call: booking becomes EXPIRED and `Hold.release` restores the seats. |
| Why can the file repository lose a change if you forget `save`? | It returns copies; `StorageSwapTest` runs the same scenario on both repositories to catch it. |
| How do you know a customer cannot use admin features? | `SecuredXxxService` (Proxy) checks the session role; `ProxyTest`; the role comes from the account. |
| Why is `App` allowed to know everything? | It is the composition root; `ArchitectureTest` forbids every other class from reaching across layers. |
| Why no Singleton? | ADR-0008. |
| What would you change with more time? | LIMITATIONS.md: session per request, SQL storage, HTTPS, real e-mail. |

## Live change request: how to answer in 20 minutes

Make an issue, a branch (`feature/NN-...`), write the **new class**, one line in `App.wire`, one test, a pull request, ask your teammate to review and merge. Typical requests and where they go:

| The teacher asks for | New class | One line in `App` | Test to copy from |
|---|---|---|---|
| a new discount ("students pay half") | `HalfPriceDiscount implements DiscountStrategy` | `kinds.put("HALF", v -> new HalfPriceDiscount())` | `DiscountStrategyTest` |
| a new report ("JSON") | `JsonSalesReport extends SalesReport` | `formats.put("json", new JsonSalesReport())` | `ReportTemplateTest` |
| a new channel ("SMS") | `SmsChannel implements DeliveryChannel` | pass it to `TimestampedChannel` instead of `ConsoleChannel` (or deliver to both) | `BridgeDecoratorTest` |
| a new booking rule ("no more than 4 seats for the arena") | `ArenaLimitCheck extends BookingCheck` | `.then(new ArenaLimitCheck())` | `BookingChecksTest` |
| a new layout ("open air, 300 seats") | `OpenAirVenueFactory extends VenueFactory` | `layouts.put("openair", ...)` | `VenueFactoryTest` |
| a new payment ("wallet") | `WalletPayment implements PaymentPort` | in the `BookingService` constructor | `ExtensionPointTest` |
| a new seat choice ("sell the back rows first") | `BackRowsFirstStrategy implements SeatSelectionStrategy` | replace `new BestAvailableStrategy()` | `SeatSelectionStrategyTest` |
| a new notification ("tell the organiser when an event is 90 % full") | a new `TixEventListener` | `publisher.subscribe(...)` | `ObserverTest` |

If the request needs you to edit an old class, say why (and what pattern would have avoided it); that is also a good answer.

## Your own pattern audit

The grading asks for an audit that **removed or simplified something**. Do it for real before v1.0 and write the result in ADR-0010. Candidates: `CheapestSeatsStrategy` (not used by the default wiring), a report format nobody needs, an interface with one implementor that does not draw a layer line.

## Slides (at most 8)

1. The problem and the domain (events, seats, holds). 2. Architecture and layers (README diagram). 3-5. Three key patterns with a class diagram each. 6. The combination (letters: Observer + Bridge + Decorator). 7. Tests and architecture rules (numbers from `mvn verify`). 8. Lessons from the live change request and the rejected patterns.

## Individual questions

Each student explains **one pattern they wrote** and **one pull request they reviewed**. Open the pull request, point at your question or suggestion in the review, and say what changed afterwards. Answers also come from the git history, so keep it honest and real.
