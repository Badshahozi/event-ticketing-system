# Requirements checklist (capstone brief, sections 5 and 9)

Status: **done** = in the code and tested, **yours** = something only the team can do (GitHub history, reflections, slides, defence).

| Requirement | Status | Evidence |
|---|---|---|
| Java 17+, Maven | done | `pom.xml` (release 17) |
| Layers domain / service / infra / ui with dependencies inward, rules in `ArchitectureTest` | done | `ArchitectureTest` (6 rules); layers checked by hand with `grep` when the code was written |
| Composition root, no hidden Singleton | done | `App.wire`; ADR-0008 |
| At least 8 patterns (2 creational, 2 structural, 3 behavioral) | done | 14 patterns + Repository: [register](PATTERN_REGISTER.md) |
| At least one combination of two patterns | done | 3 combinations in the register |
| At least 2 rejected patterns with reason and ADR | done | Singleton, Visitor (own ADRs), Facade, Command, Mediator (ADR-0010) |
| JUnit 5 tests for every registered pattern | done | table "Tests" column; `check-deliverables.sh` checks the names exist |
| Coverage of at least 60 % (JaCoCo gate) | **run `mvn verify`** | gate in `pom.xml`; 217 tests; the gate could not be measured where the code was written |
| No test depends on a database or the network | done (see note) | in-memory and temp-folder tests; two tests use a local loopback port (see LIMITATIONS) |
| Persistence behind a Repository; second implementation switchable | done | `InMemoryRepository`, `FileRepository`; `StorageSwapTest` |
| User interface separate from the service layer | done | `web` and `ui` call `*Operations` interfaces only |
| README with architecture diagram | done | `README.md` |
| `docs/PATTERN_REGISTER.md`, at least 5 ADRs from the template | done | 11 ADRs, `docs/adr/template.md` |
| Extension point (new class only) | done | `ExtensionPointTest` (six variants) |
| Undo / history with a test that the state returns exactly | done | `SeatHoldMementoTest`, `BookingFlowTest` |
| 10 user stories with acceptance criteria | done | 14 in [USER_STORIES.md](USER_STORIES.md) |
| `scripts/check-deliverables.sh` | done | run it; `--release` before v1.0 |
| GitHub: private repo, teacher as collaborator, protected `main`, board, milestones M1-M5 | **yours** | [GITHUB_SETUP.md](GITHUB_SETUP.md) |
| Issue first, branch per issue, conventional commits, PR with review | **yours** | the history is your evidence; see CONTRIBUTING.md |
| At least 10 meaningful commits and 2 reviewed PRs per student | **yours** | individual adjustment, section 11 |
| Release tags v0.1 ... v1.0 with notes (minimum 3) | **yours** | tag plan in GITHUB_SETUP.md |
| `docs/reflection-<handle>.md` for every student | **yours** | `docs/reflection-TEMPLATE.md` |
| At most 8 slides | **yours** | outline in DEFENCE_PREP.md |
| Defence: demo, three patterns, live change request, individual questions | **yours** | [DEFENCE_PREP.md](DEFENCE_PREP.md) |
| Section 12: AI use | **yours** | every student must be able to explain every class; say how AI was used (see DEFENCE_PREP.md) |
