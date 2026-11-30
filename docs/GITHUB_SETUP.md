# GitHub setup, issues, milestones and tags

The repository history is part of the grade ("a teacher must be able to see who did what and why"). This guide sets the board up. **The commits, pull requests and reviews must be real work by the person named on them.** Nothing here (and no script) creates fake history.

## 1. Create the repository (once)

```bash
cd event-ticketing
git init -b main
git add . && git commit -m "chore: import project skeleton"
gh repo create <team>/event-ticketing --private --source=. --push      # or create it on github.com and push
```

In *Settings > Collaborators* add the teammates and the teacher. In *Settings > Branches* protect `main`: require a pull request, require 1 approval, require the status check **build** (the CI job in `.github/workflows/ci.yml`). Create a Project board (Backlog, In progress, In review, Done).

Before the first commit run `mvn verify` once. ArchUnit and the JaCoCo gate were not run where this code was written; if anything fails, fix it in your own first commit (that is normal and a good story for the defence).

## 2. Milestones and the issue list

Create milestones **M1 ... M5**. Every issue has acceptance criteria (use the issue template) and a milestone.

| M | Goal | Issues (title: files / pattern) | Tag |
|---|---|---|---|
| **M1 Foundation** | Team, repo, CI green, requirements | 1. Requirements: 10 user stories with acceptance criteria (`docs/USER_STORIES.md`) · 2. ADR-0001 layers and package rules + `ArchitectureTest` · 3. CI workflow and branch protection · 4. README skeleton with architecture diagram | v0.1 |
| **M2 Core domain** | Main use case with 4+ patterns, in-memory Repository, console UI | 5. Seat map as Composite + Iterator (`domain/Seat*`) · 6. Event with Builder + validation · 7. Venue layouts with Factory Method · 8. Booking service: hold and pay, in-memory `Repository` · 9. Payment Adapter for the legacy gateway · 10. Observer: publisher, audit log · 11. Template Method for sales reports · 12. Console menu end to end | v0.2 |
| **Checkpoint** | Pattern audit | 13. Audit: smells, drop or simplify one design; ADR-0010; update the register | |
| **M3 Advanced patterns** | State, Strategy, Builder, Composite, Proxy or Bridge; 7+ patterns | 14. State: `BookingState` · 15. Strategy: discounts and promo codes · 16. Strategy: seat selection (best available) · 17. Proxy: roles for every service · 18. Bridge + Decorator: ticket letters · 19. Extension-point test (new class only) | v0.3 |
| **M4 Architecture and persistence** | Chain, Memento, second Repository, ArchUnit, 60 % | 20. Chain of Responsibility: booking rules · 21. Memento: hold and release, expiry · 22. FileRepository + `StorageSwapTest` · 23. REST API and web site · 24. Coverage to 60 % (JaCoCo gate) | v0.4 |
| **M5 Release** | Docs, rejected-pattern ADRs, reflections, defence | 25. ADR-0008 Singleton and ADR-0009 Visitor rejected · 26. Pattern register complete + `check-deliverables.sh --release` green · 27. Reflections (one per student) · 28. Slides (8) and demo script · 29. Release notes and tag v1.0 | v1.0 |

`scripts/create-issues.sh` (needs the GitHub CLI `gh`, logged in, run inside the cloned repo) creates the five milestones and the 29 issues above so you do not have to type them. Edit the assignees afterwards: **each student must own issues** (the individual adjustment needs at least 10 meaningful commits and 2 reviewed pull requests each).

## 3. Daily rules (from the brief)

* Issue first. Branch per issue: `feature/12-booking-state`, `fix/15-...`, `docs/18-adr-strategy`. Never commit to `main`.
* Conventional commits, small, one idea each: `feat: add BookingState machine (#14)`.
* Pull request from the template, with `Closes #14` and the pattern named. CI green. **Someone else reviews** and asks at least one real question or makes one suggestion.
* At the end of a milestone the maintainer tags and writes release notes: `git tag -a v0.2 -m "M2 core domain" && git push origin v0.2`, then *Releases > Draft a new release* from the tag.

## 4. How to make the code your own (read this)

The code in this folder is complete, which is different from a project built step by step. To use it honestly:

1. Read the classes in milestone order (the table above) and run the tests of each pattern.
2. Rebuild or rewrite the parts you are responsible for in your own words, and commit **your** work in steps as you really do it. A class you cannot explain is a risk at the defence.
3. Write your own reflection (`docs/reflection-<handle>.md`) with real answers, including what you did not understand at first.
4. If AI helped, say so as the course requires (brief, section 12).
