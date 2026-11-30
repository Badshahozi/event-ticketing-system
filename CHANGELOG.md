# Changelog

Write the release notes of each tag here and on the GitHub release page.

## 1.0.0 - release
* Events with Composite seat maps (hall 40, theatre 96, arena 178 seats), Builder validation and Factory Method layouts.
* Booking with a 10-minute hold (Memento), State lifecycle, Chain of Responsibility rules, promo codes (Strategy), best-available seats (Strategy).
* Payment through an Adapter; e-ticket and cancellation letters through Bridge, Decorator and Observer; sales reports with Template Method (CSV, text, HTML).
* Roles through Proxy (customer, gate staff, organiser); sign-up with approval; password change and reset.
* Repository with memory and file implementations; REST API and responsive web site; console menu.
* 217 tests, ArchUnit layer rules, JaCoCo gate at 60 %, CI, 11 ADRs, pattern register, user stories, defence preparation.

## Tag plan

| Tag | Milestone | Content |
|---|---|---|
| v0.1 | M1 | Repository, CI, user stories, ADR-0001, `ArchitectureTest` |
| v0.2 | M2 | Seat map, events, booking in memory, Adapter, Observer, reports, console UI |
| v0.3 | M3 | State, Strategy, Proxy, Bridge and Decorator, extension-point test |
| v0.4 | M4 | Chain, Memento, file Repository, REST API and web site, coverage gate |
| v1.0 | M5 | Rejected-pattern ADRs, register, reflections, slides, defence |
