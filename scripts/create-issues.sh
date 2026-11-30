#!/usr/bin/env bash
# Creates milestones M1-M5 and the 29 planned issues in the current GitHub repository (needs: gh auth login).
# Usage (inside the cloned repo):  bash scripts/create-issues.sh
set -e
command -v gh >/dev/null || { echo "Install the GitHub CLI (gh) and run: gh auth login"; exit 1; }
REPO=$(gh repo view --json nameWithOwner -q .nameWithOwner)
echo "Repository: $REPO"
for m in "M1 Foundation" "M2 Core domain" "M3 Advanced patterns" "M4 Architecture and persistence" "M5 Release and defence"; do
  gh api "repos/$REPO/milestones" -f title="$m" >/dev/null 2>&1 && echo "milestone: $m" || echo "milestone exists: $m"
done
issue() {  # milestone | title | acceptance criteria
  gh issue create --title "$2" --milestone "$1" --label task --body "**Goal**
$2

**Acceptance criteria**
- [ ] $3
- [ ] \`mvn verify\` is green
- [ ] Docs updated if behaviour changed

**Pattern or ADR involved (if any)**
see docs/PATTERN_REGISTER.md" >/dev/null && echo "  issue: $2"
}
gh label create task --color 0e8a16 --description "A piece of work" 2>/dev/null || true
M1="M1 Foundation"; M2="M2 Core domain"; M3="M3 Advanced patterns"; M4="M4 Architecture and persistence"; M5="M5 Release and defence"
issue "$M1" "Requirements: 10 user stories with acceptance criteria" "docs/USER_STORIES.md has at least 10 stories, each with testable criteria"
issue "$M1" "ADR-0001 layers and package rules, ArchitectureTest" "ArchitectureTest fails when a layer points the wrong way"
issue "$M1" "CI workflow and branch protection" "Pull requests need review and a green build before merge"
issue "$M1" "README skeleton with architecture diagram" "README explains the domain, how to run and shows the diagram"
issue "$M2" "Seat map as Composite and Iterator" "Counts and search work on a seat, a row and the whole venue; test per level"
issue "$M2" "Event with Builder and validation" "Invalid events are refused with clear messages"
issue "$M2" "Venue layouts with Factory Method" "Hall, theatre and arena build checked seat maps"
issue "$M2" "Booking service: hold and pay with in-memory Repository" "A customer can hold seats and pay; seats become sold"
issue "$M2" "Payment Adapter for the legacy gateway" "Approved, declined and crashing gateway are all handled"
issue "$M2" "Observer: publisher and audit log" "Services publish events; the audit log lists the latest first"
issue "$M2" "Template Method for sales reports" "CSV, text and HTML share the same steps"
issue "$M2" "Console menu end to end" "List events, book, pay and see tickets from the console"
issue "$M2" "Pattern audit (checkpoint)" "ADR-0010 lists patterns kept and rejected; the register is updated"
issue "$M3" "State: BookingState" "Illegal transitions are refused with a helpful message"
issue "$M3" "Strategy: discounts and promo codes" "Percent, fixed and buy-N-get-one-free codes, each tested alone"
issue "$M3" "Strategy: seat selection (best available)" "Neighbouring seats near the middle of the first row that fits"
issue "$M3" "Proxy: roles for every service" "Customer, staff and admin rules tested without HTTP"
issue "$M3" "Bridge and Decorator: ticket letters" "Three messages through any channel, each with a time"
issue "$M3" "Extension-point test: new classes only" "Six new variants added without editing existing classes"
issue "$M4" "Chain of Responsibility: booking rules" "Each rule is one class; the first refusal wins"
issue "$M4" "Memento: hold, release and expiry" "Release restores the exact earlier state; expiry frees seats"
issue "$M4" "FileRepository and StorageSwapTest" "Same scenario on memory and file; data survives a restart"
issue "$M4" "REST API and web site" "All user stories work in the browser; strict CSP; no horizontal scroll on a phone"
issue "$M4" "Coverage to 60 percent (JaCoCo gate)" "mvn verify fails below 60 percent line coverage"
issue "$M5" "ADR-0008 Singleton and ADR-0009 Visitor rejected" "Each ADR has context, options, decision, consequences"
issue "$M5" "Pattern register complete, check-deliverables --release green" "scripts/check-deliverables.sh --release passes"
issue "$M5" "Reflections: one per student" "docs/reflection-<handle>.md exists for every student"
issue "$M5" "Slides (8) and demo script" "Slides follow the outline in docs/DEFENCE_PREP.md"
issue "$M5" "Release notes and tag v1.0" "Tag v1.0 with release notes"
echo "Done. Assign the issues to the people who will really do them."
