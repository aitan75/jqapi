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

For the D1 Studio check, inspect the locked engines and both README descriptions:

```bash
node - <<'NODE'
const { packages } = require('./jqapi-web/package-lock.json')
for (const name of ['vite', '@vitejs/plugin-react', 'oxlint', 'vitest']) {
  const { version, engines } = packages[`node_modules/${name}`]
  console.log(name, version, engines.node)
}
NODE
grep -nE 'Node(\.js)?|development suite' README.md jqapi-web/README.md
grep -n 'node-version:' .github/workflows/web.yml
```

Confirm that both READMEs give Node 20.19+ within Node 20 or 22.12+ for
starting or building Studio, and Node 20.19–20.x, 22.12–22.x, or 24+ for the
full development suite. Node 23 is a boundary check for the wording: it
satisfies Vite's declaration and falls outside Vitest's. Both READMEs should
identify Node 22 as the CI major. Record the range comparison as a
`name-check` in the audit. Separately record the V3 README startup run and
its exact Node 22 version.

## V3. Commands and examples

Use a clean checkout with JDK 25, Maven 3.9+ and Node 22.12 or later within
Node 22. Start with the two README quick-start blocks in their stated
directories. Check that the library installs and that Studio serves its home
page, then stop the dev server.

Inventory changed runnable instructions and examples from
`git diff 8f8d031` across the documentation set, including renamed pages.
Record the page and command or snippet, check method and result in the audit.
Use `run` for runnable shell commands, `compile` or `run` for complete Java
programs, and `name-check` for snippets reviewed against source or checked
against an existing test. Record expected errors and distinguish checks that
could not run from passing checks.

| Documentation | Check |
| --- | --- |
| Root README and manual installation | Run the Maven package and install commands. Check the JAR coordinates and the dependency snippet. Run the coin-flip program and check the Bell sampling example. |
| Root and Studio README engine regeneration | Install the core, build the bridge with JDK 25 and run the documented copy in a disposable checkout. Run Studio checks against the copied bridge. |
| Studio README development | Run install, dev, lint, test, build and preview. Verify dev and preview respond over HTTP. Check the Chromium setup and run the end-to-end suite. Run both benchmark scripts as smoke checks, without comparing timings. |
| Changed manual and API examples | Run complete programs and check partial snippets against current signatures, fixtures or the existing tests. Record which method each item used. |

## V4. API index and signatures

Run this inventory from the repository root. It checks public declarations in
the current Java sources and the annotated JavaScript exports. For every
exception, confirm the audit gives a reason. Separately compare the documented
signatures, exceptions and behavior with the source and record the 10-item
sample for SC-004.

```bash
python3 -I - <<'EOF'
from pathlib import Path
import re

index = Path('docs/api/README.md').read_text()
audit = Path('specs/011-align-project-docs/audit.md').read_text()
exception_rows = [line for line in audit.splitlines() if '| out-of-scope |' in line]
declaration = re.compile(
    r'^( *)public (?:(?:static|final|abstract|sealed|non-sealed) )*'
    r'(?:class|interface|enum|record|@interface) (\w+)', re.M
)
listed = set(re.findall(r'`([\w.]+)(?=[`(])', index))
missing = []
for path in sorted(Path('src/main/java').rglob('*.java')):
    owners = []
    for indent, name in declaration.findall(path.read_text()):
        while owners and owners[-1][0] >= len(indent):
            owners.pop()
        qualified_name = '.'.join([owner for _, owner in owners] + [name])
        owners.append((len(indent), name))
        if qualified_name in listed:
            continue
        if not any(f'`{qualified_name}`' in row for row in exception_rows):
            missing.append(f'type {qualified_name}')

bridge = Path('jqapi-wasm/src/main/java/org/aitan/jqapi/wasm/JqapiBridge.java')
exports = re.findall(r'@JSExport\s+public static \w+ (\w+)\(', bridge.read_text())
missing.extend(f'export {name}' for name in exports if name not in listed)
for item in missing:
    print(f'Missing from index and applicable audit exceptions: {item}')
print(f'{len(exports)} bridge exports checked, {len(missing)} missing entries')
raise SystemExit(bool(missing))
EOF
```

## V5. Changelog

```bash
git log v1.1.1..8f8d031 --merges --format='%h %s'
python3 -I - <<'EOF'
from pathlib import Path
import re
import subprocess

tagged = subprocess.check_output(['git', 'show', 'v1.1.1:CHANGELOG.md'], text=True)
current = Path('CHANGELOG.md').read_text()
release = '\n## 1.1.1 - '
unreleased, current_releases = current.split(release, 1)
_, tagged_releases = tagged.split(release, 1)
assert current_releases == tagged_releases, 'Released changelog differs from v1.1.1'
assert re.findall(r'^### (.+)$', unreleased, re.M) == ['Added', 'Changed', 'Fixed', 'Security']
assert not re.search(r'\([^()\n]*#\d+[^()\n]*\)', unreleased), 'Unreleased contains an issue or PR reference'
print('Changelog format and released sections verified')
EOF
```

Compare every user-facing PR in the reference range with the entries, using
[research R1](research.md#r1-reference-state-and-what-counts-as-user-facing).
Check migration steps for changes to accepted input or output. The format
check includes working-tree edits.

## V6. Names and scope

```bash
git ls-files docs | grep -E '/[0-9]+-[a-z][^/]*$'
git grep -n -i -E 'phase [0-9a-c]{1,2}[),. ]' -- README.md jqapi-web/README.md docs/api docs/manual
git diff --name-only 8f8d031 | grep -v -E '^((README\.md|CHANGELOG\.md|jqapi-web/README\.md|docs/java-25-review\.md)$|docs/(api|manual|benchmarks)/.*\.md$|specs/011-align-project-docs/)'
```

**Expected**: All three print nothing. Baseline at `8f8d031`: three `109-*` pages and seven phase labels in `docs/api/openqasm.md`, `docs/manual/openqasm.md` and `jqapi-web/README.md` ([research R7, R8](research.md#r7-studio-readme-and-internal-references)). Dated benchmark directories are not matched.

## Regression

Compare core, bridge and Studio suite results at the audit baseline and candidate using equivalent toolchains. Use paired CI runs or disposable checkouts. Record the revision, tool versions, test counts and failures, or why a check is unexecuted. In local runs, rebuild and copy the bridge before running Studio lint, unit, build and end-to-end checks.
