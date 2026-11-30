# Event Ticketing

Capstone project 6 of the Design Patterns course: **events, seat maps, booking with a timed hold, promo codes and e-tickets.**
Java 17, Maven, JUnit 5, no runtime libraries. A web site, a REST API and a console menu sit on top of one layered core.

**Team:** Farhad Matiullah Leval (add the other team members and their GitHub handles here)

## What it does

| Who | What they can do |
|---|---|
| **Customer** | Browse events, choose seats on a seat map (or ask for the "best available"), hold them for 10 minutes, apply a promo code, pay with a test card, keep the e-tickets, cancel (paid orders are refunded). |
| **Gate staff** | Check a ticket in at the entrance. Each ticket code works once. |
| **Organiser (administrator)** | Create events from a venue layout, cancel an event (all bookings are refunded and tickets voided), create promo codes, download sales reports (CSV, text, HTML), approve staff accounts, read the activity log. |

The main use case: *a customer picks seats, the seats are held, the customer pays, and receives tickets that the gate can verify exactly once.*

## Run it (one command)

You need **Java 17+**, **Maven 3.9+** and **Python 3** (only to create the `.env` file).

```bash
python3 scripts/setup_env.py     # first time only: creates .env with a random admin password
bash scripts/run-web.sh          # starts the site on http://localhost:8080 (data kept in ./data)
```

Open <http://localhost:8080>. Sign in as `admin` with the password in `.env` (`TIX_ADMIN_PASSWORD`), or choose **Create account** to become a customer.
Test cards for the practice shop: `Visa ending 4242` (approved), `declined`, `without funds`, `gateway error`.

Other ways to start:

```bash
mvn -q compile exec:java -Dexec.args="--web --storage=memory"     # nothing is saved
mvn -q compile exec:java                                           # console menu, in memory
mvn verify                                                         # tests + architecture rules + coverage gate
bash scripts/check-deliverables.sh                                 # checks the non-code deliverables
```

In VS Code press **F5** and choose a launch configuration (`.vscode/launch.json`).

## Architecture

Dependencies point inward. Only `App` (the composition root) knows every concrete class. `ArchitectureTest` enforces the rules.

```mermaid
flowchart LR
  subgraph Interfaces
    WEB["web: Api, WebServer, Json"]
    UI["ui: ConsoleMenu"]
  end
  subgraph Service
    PX["Secured* services (Proxy)"]
    SV["EventService, BookingService, TicketService, PromoService, ReportService"]
    PT["Patterns: Strategy, Chain, Bridge, Observer, Template Method, Factory Method"]
  end
  subgraph Domain
    DM["Event (Builder), SeatGroup/Seat (Composite), Hold/Memento, BookingState (State), Booking, Ticket, PromoCode"]
  end
  subgraph Infra
    RP["InMemoryRepository, FileRepository (Repository)"]
    AD["GatewayPaymentAdapter (Adapter), OutboxChannel, ConsoleChannel"]
  end
  APP["App (composition root)"]
  WEB --> PX
  UI --> PX
  PX --> SV
  SV --> PT
  SV --> DM
  RP --> DM
  AD --> SV
  APP -.wires.-> WEB
  APP -.wires.-> UI
  APP -.wires.-> RP
  APP -.wires.-> AD
```

More diagrams (seat-map Composite, Hold/Memento, Bridge, Chain of Responsibility, booking State machine): [docs/UML.md](docs/UML.md).

## Patterns (14 entries, 3 combinations, 4 rejected)

Creational: **Factory Method** (venue layouts), **Builder** (events). Structural: **Composite** (seat map), **Proxy** (roles), **Adapter** (payment gateway), **Decorator** (timestamps), **Bridge** (messages x channels). Behavioural: **Memento** (hold and release), **Strategy** (discounts, seat selection), **Observer** (publisher and listeners), **State** (booking lifecycle), **Chain of Responsibility** (booking rules), **Template Method** (sales reports), **Iterator** (seat traversal). Architecture: **Repository** with a second implementation.

Full table with classes, tests and alternatives: [docs/PATTERN_REGISTER.md](docs/PATTERN_REGISTER.md). Decisions: [docs/adr](docs/adr).

## Extension points (Open/Closed)

A new variant is a new class plus one line in `App`:

| To add | Write | Register in `App` |
|---|---|---|
| a promo kind | a `DiscountStrategy` | `kinds.put("NAME", ...)` |
| a report format | a `SalesReport` subclass | `formats.put("name", ...)` |
| a venue layout | a `VenueFactory` subclass | `layouts.put("name", ...)` |
| a delivery channel | a `DeliveryChannel` | the channel passed to `TimestampedChannel` |
| a booking rule | a `BookingCheck` subclass | `.then(new ...)` in the chain |
| a payment type | a `PaymentPort` | the `BookingService` constructor |

`ExtensionPointTest` does all six without editing an existing class.

## Storage

Behind the `Repository` interface there are two implementations: `InMemoryRepository` and `FileRepository` (Java serialization, one file per kind, atomic replace). `--storage=memory|file` chooses one; the services do not change (`StorageSwapTest` runs the same scenario on both and restarts over the same folder).

## Folder map

```
src/main/java/com/eventtix/{domain,service,infra,ui,web}/   the layers
src/main/java/com/eventtix/App.java                         composition root
src/main/resources/web/                                     the web site (HTML, CSS, JS)
src/test/java/com/eventtix/                                 tests, one class per pattern and service
docs/                                                       register, ADRs, stories, UML, API, security
scripts/                                                    run-web.sh, setup_env.py, check-deliverables.sh
```

## Documentation

[Codespaces run guide](docs/CODESPACES.md) · [Pattern register](docs/PATTERN_REGISTER.md) · [ADRs](docs/adr) · [User stories](docs/USER_STORIES.md) · [UML](docs/UML.md) · [REST API](docs/API.md) · [Security](docs/SECURITY.md) · [Limitations](docs/LIMITATIONS.md) · [Requirements checklist](docs/REQUIREMENTS_CHECKLIST.md) · [Defence preparation](docs/DEFENCE_PREP.md) · [GitHub setup and issue list](docs/GITHUB_SETUP.md) · [Contributing](CONTRIBUTING.md) · [Changelog](CHANGELOG.md)

## Libraries

Runtime: none (the JDK's `com.sun.net.httpserver` serves the site). Test: JUnit 5, ArchUnit. Build: JaCoCo (coverage gate 60 %). No library implements a pattern for us.
