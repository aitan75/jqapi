# Validation guide — Align project documentation with the current state

Run from the repository root on the feature branch. Each section verifies one rule in the [documentation contract](contracts/documentation-contract.md). Record results in `audit.md` as described in the [data model](data-model.md#example-check-record).

The documentation set (FR-001):

```bash
DOCS="README.md CHANGELOG.md jqapi-web/README.md docs/java-25-review.md $(git ls-files 'docs/api/*.md' 'docs/manual/*.md' 'docs/benchmarks/*.md' 'docs/benchmarks/**/*.md')"
```

## V1. Links and anchors

Prerequisite: Python 3. The script needs no packages. It uses GitHub's heading slug rules (lowercase, drop punctuation except `-` and `_`, spaces to `-`).

```bash
python3 -I - $DOCS <<'EOF'
import os, re, sys
slug = lambda h: re.sub(r'[^\w\- ]', '', h.strip().lower().replace('`', '')).replace(' ', '-')
heads = lambda p: {slug(m) for m in re.findall(r'^#{1,6}\s+(.*)$', open(p, encoding='utf-8').read(), re.M)}
bad = 0
for f in sys.argv[1:]:
    for t in re.findall(r'\]\(([^)\s]+)\)', open(f, encoding='utf-8').read()):
        if re.match(r'[a-z]+:', t): continue
        path, _, anchor = t.partition('#')
        target = os.path.normpath(os.path.join(os.path.dirname(f), path)) if path else f
        if not os.path.exists(target) or (anchor and target.endswith('.md') and anchor not in heads(target)):
            print(f'{f}: {t}'); bad += 1
print('broken', bad); sys.exit(bad > 0)
EOF
```

**Expected**: `broken 0`. Baseline at `8f8d031`: 4 broken anchors into `docs/api/quantum.md` ([research R4](research.md#r4-links-and-anchors)).

## V2. Versions

```bash
grep -n -E 'Java [0-9]+|JDK [0-9]+|TeaVM [0-9.]+|Maven [0-9.]+|Node(\.js)? ?[0-9.]+|[0-9]+\.[0-9]+\.[0-9]+' $DOCS | grep -v '^CHANGELOG.md:.*## '
grep -n -E '<version>|maven.compiler.release|teavm.version' pom.xml jqapi-wasm/pom.xml
grep -n -E '"(react|vite|vitest|typescript|konva|@playwright/test)"' jqapi-web/package.json
grep -n 'node-version\|java-version' .github/workflows/*.yml
```

**Expected**: Each version in the first output matches a build or CI fact, sits in a historical record or released changelog section, or is explained in the text.

## V3. Commands and examples

Run the commands the README and manuals present as runnable, on JDK 25, Maven 3.9+ and Node 22:

```bash
mvn -B -DskipTests install
```

```bash
mvn -f jqapi-wasm/pom.xml -B clean package
```

```bash
npm --prefix jqapi-web ci --ignore-scripts
```

```bash
npm --prefix jqapi-web run dev
```

**Expected**: Each succeeds, and `run dev` serves Studio. A command that cannot run locally (missing JDK 25 or browsers) is recorded as `unexecuted` with the reason; CI is the authoritative run. Java snippets are name-checked in V4 and compiled only when presented as complete programs.

## V4. API names

```bash
for f in $(git ls-files 'src/main/java/*.java'); do n=$(basename "$f" .java)
  grep -qE "^public (final |abstract |sealed |non-sealed )*(class|interface|record|enum) $n\b" "$f" || continue
  grep -rqw "$n" docs/api docs/manual README.md || echo "undocumented $f"; done
grep -A1 '@JSExport' jqapi-wasm/src/main/java/org/aitan/jqapi/wasm/JqapiBridge.java | grep -o 'String [a-zA-Z]*(' | cut -d' ' -f2 | tr -d '(' | while read e; do grep -qw "$e" docs/api/browser-bridge.md || echo "undocumented export $e"; done
```

**Expected**: Every type printed is listed in `audit.md` as an intentional implementation detail ([research R5](research.md#r5-api-reference-coverage)); no export is printed. Method names, parameters and `@throws` in each reference section match the source for the sampled 10 items (SC-004).

## V5. Changelog

```bash
git log v1.1.1..HEAD --merges --format='%s%n%b' | grep -v '^$' | paste - - | grep -v dependabot
git diff v1.1.1 HEAD -- CHANGELOG.md | sed -n '/## 1.1.1/,$p'
grep -n '^## \|^### ' CHANGELOG.md | sed -n '1,12p'
```

**Expected**: Every user-facing PR in the first list ([research R1](research.md#r1-reference-state-and-what-counts-as-user-facing)) has an *Unreleased* entry. The second output shows no change to released sections other than the R2 restoration. *Unreleased* has each category heading once.

## V6. Names and scope

```bash
git ls-files docs | grep -E '/[0-9]+-[a-z][^/]*$'
git grep -n -i -E 'phase [0-9a-c]{1,2}[),. ]' -- README.md jqapi-web/README.md docs/api docs/manual
git diff --name-only main...HEAD | grep -v -E '^(README.md|CHANGELOG.md|jqapi-web/README.md|docs/(api|manual|benchmarks)/|docs/java-25-review.md|specs/011-align-project-docs/)'
```

**Expected**: All three print nothing. Baseline at `8f8d031`: three `109-*` pages and seven phase labels in `docs/api/openqasm.md`, `docs/manual/openqasm.md` and `jqapi-web/README.md` ([research R7, R8](research.md#r7-studio-readme-and-internal-references)). Dated benchmark directories are not matched.

## Regression

Documentation changes do not alter code, so the suites must give the same results as on `main` (SC-006). CI runs them on the PR; locally, `mvn -B verify` is sufficient evidence for the JVM side.
