# Contributing

1. Pick an issue and say so in a comment. One person per issue.
2. Create a branch from `main`: `git switch -c feature/12-booking-state` (or `fix/...`, `docs/...`). Never commit to `main`.
3. Keep the layers: `ui`/`web` -> `service` -> `domain`; `infra` implements the interfaces. `ArchitectureTest` fails the build otherwise.
4. Write a test for every new rule. Run `mvn verify` before pushing (it must stay green; coverage gate 60 %).
5. Never commit `.env`, `data/` or `target/` (they are in `.gitignore`). Run `git status` before every commit.
6. Commit messages, conventional style and small: `feat: add BookingState machine (#14)`, `fix: release seats when payment fails (#21)`, `docs: ADR for Memento (#22)`.
7. Push the branch and open a pull request from the template; name the pattern you touched and write `Closes #NN`. Another team member reviews it (at least one real question or suggestion); merge only when CI is green.
8. Adding a pattern or rejecting one: write a short ADR in `docs/adr/` (copy `template.md`) and update `docs/PATTERN_REGISTER.md`. Run `bash scripts/check-deliverables.sh`.

## Extension points

* New promo kind: implement `DiscountStrategy`, add one line `kinds.put(...)` in `App`.
* New report format: subclass `SalesReport`, add one line `formats.put(...)` in `App`.
* New venue layout: subclass `VenueFactory`, add one line `layouts.put(...)` in `App`.
* New delivery channel: implement `DeliveryChannel`, use it where `App` builds the channel.
* New booking rule: subclass `BookingCheck`, add `.then(new ...)` to the chain in `App`.
* New payment type: implement `PaymentPort`, pass it to `BookingService` in `App`.
