#!/usr/bin/env bash
# Checks the non-code deliverables of the capstone (brief, section 9).
#   bash scripts/check-deliverables.sh            normal checks (CI runs this)
#   bash scripts/check-deliverables.sh --release  also requires reflections and release tags (run before v1.0)
set -u
cd "$(dirname "$0")/.."
RELEASE=0; [ "${1:-}" = "--release" ] && RELEASE=1
FAIL=0; WARN=0
ok()   { echo "  ok    $1"; }
bad()  { echo "  FAIL  $1"; FAIL=$((FAIL+1)); }
warn() { echo "  warn  $1"; WARN=$((WARN+1)); }
need() { if [ "$2" = "1" ]; then ok "$1"; else bad "$1"; fi; }

echo "Files"
for f in README.md LICENSE pom.xml .github/workflows/ci.yml docs/PATTERN_REGISTER.md docs/USER_STORIES.md docs/adr/template.md \
         src/test/java/com/eventtix/ArchitectureTest.java scripts/run-web.sh; do
  [ -f "$f" ] && ok "$f" || bad "missing $f"
done

echo "README"
grep -q '```mermaid' README.md && ok "architecture diagram (mermaid)" || bad "README has no mermaid architecture diagram"
if grep -n -i -E 'TODO|FIXME|lorem ipsum|<team>|<github-handle>|<your' README.md >/tmp/readme_placeholders.$$ 2>/dev/null; then
  bad "README still has placeholder text:"; sed 's/^/        /' /tmp/readme_placeholders.$$
else ok "no placeholder text in README"; fi
rm -f /tmp/readme_placeholders.$$

REG=docs/PATTERN_REGISTER.md
echo "Pattern register"
ROWS=$(grep -c -E '^\| [0-9]+ \|' "$REG")
[ "$ROWS" -ge 8 ] && ok "$ROWS pattern rows (need 8)" || bad "only $ROWS pattern rows (need 8)"
C=$(grep -E '^\| [0-9]+ \|' "$REG" | grep -c '(Creational)')
S=$(grep -E '^\| [0-9]+ \|' "$REG" | grep -c '(Structural)')
B=$(grep -E '^\| [0-9]+ \|' "$REG" | grep -c '(Behavioral)')
[ "$C" -ge 2 ] && ok "$C creational (need 2)" || bad "$C creational (need 2)"
[ "$S" -ge 2 ] && ok "$S structural (need 2)" || bad "$S structural (need 2)"
[ "$B" -ge 3 ] && ok "$B behavioral (need 3)" || bad "$B behavioral (need 3)"
grep -q -i 'combination' "$REG" && ok "a combination of patterns is documented" || bad "no combination of patterns documented"
REJ=$(awk '/^## Rejected patterns/{f=1;next} /^## /{f=0} f && /^\| \*\*/{n++} END{print n+0}' "$REG")
[ "$REJ" -ge 2 ] && ok "$REJ rejected patterns (need 2)" || bad "$REJ rejected patterns (need 2)"
for col in Lecture Alternative; do grep -q "$col" "$REG" && ok "register has a $col column" || bad "register has no $col column"; done

# every `ClassName` in a table row must exist as a class in src (a pattern named but absent costs points)
MISSING=0
for name in $(grep -E '^\| ' "$REG" | grep -o '`[A-Z][A-Za-z0-9]*[A-Za-z0-9]\(\.[A-Z][A-Za-z]*\)\?`' | tr -d '`' | sed 's/\..*//' | sort -u); do
  if ! find src -name "$name.java" | grep -q .; then echo "        class named in the register but not found: $name"; MISSING=$((MISSING+1)); fi
done
[ "$MISSING" -eq 0 ] && ok "every class named in the register exists" || bad "$MISSING class(es) named in the register do not exist"

echo "ADRs"
N=$(ls docs/adr 2>/dev/null | grep -c -E '^[0-9]{4}-.*\.md$')
[ "$N" -ge 5 ] && ok "$N ADRs (need 5)" || bad "$N ADRs (need 5)"
R=$(grep -l -i -E 'rejected' docs/adr/[0-9]*.md 2>/dev/null | wc -l)
[ "$R" -ge 2 ] && ok "$R ADRs about rejected patterns (need 2)" || bad "$R ADRs about rejected patterns (need 2)"
for f in docs/adr/[0-9]*.md; do
  grep -q -E '^Status:' "$f" && grep -q -E '^## (Decision)' "$f" || bad "$f lacks Status or Decision"
done

echo "User stories"
US=$(grep -c -E '^\| US-[0-9]+ \|' docs/USER_STORIES.md)
[ "$US" -ge 10 ] && ok "$US user stories (need 10)" || bad "$US user stories (need 10)"

echo "Code rules"
REPOS=$(grep -rl --include=*.java -E 'implements (Repository|AccountStore)' src/main | wc -l)
[ "$REPOS" -ge 2 ] && ok "second repository implementation present ($REPOS implementing classes)" || bad "need two Repository implementations"
grep -q '<minimum>0.60</minimum>' pom.xml && ok "JaCoCo gate at 60%" || bad "JaCoCo gate (60%) missing in pom.xml"
grep -q 'archunit' pom.xml && ok "ArchUnit in pom.xml" || bad "ArchUnit missing in pom.xml"
grep -rq 'Singleton' src/main --include=*.java -l && warn "the word Singleton appears in src/main; if you use one, an ADR must explain it" || ok "no Singleton in the code"
TESTS=$(find src/test -name '*Test.java' | wc -l)
[ "$TESTS" -ge 15 ] && ok "$TESTS test classes" || bad "only $TESTS test classes"

echo "Reflections and release tags"
REFL=$(ls docs/reflection-*.md 2>/dev/null | grep -v -i 'TEMPLATE' | wc -l)
if [ "$REFL" -ge 1 ]; then ok "$REFL reflection file(s)"; elif [ $RELEASE -eq 1 ]; then bad "no docs/reflection-<handle>.md yet (every student needs one)"; else warn "no docs/reflection-<handle>.md yet (needed for v1.0)"; fi
if git rev-parse --git-dir >/dev/null 2>&1; then
  TAGS=$(git tag -l 'v*' | wc -l)
  if [ "$TAGS" -ge 3 ] && git tag -l | grep -q '^v1\.0'; then ok "$TAGS release tags including v1.0"
  elif [ $RELEASE -eq 1 ]; then bad "release tags: found $TAGS (need at least 3 and the last must be v1.0)"
  else warn "release tags: found $TAGS (need at least 3, the last v1.0)"; fi
else warn "not a git repository: tags not checked"; fi

echo
if [ $FAIL -eq 0 ]; then echo "All checks passed ($WARN warning(s))."; exit 0; else echo "$FAIL check(s) failed, $WARN warning(s)."; exit 1; fi
