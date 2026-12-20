# Feature Specification: Align project documentation with the current state

**Feature Branch**: Unassigned

**Created**: 2026-12-20

**Status**: Draft

**Input**: User description: "Create a specification to align all the documentation in the project (README, CHANGELOG, docs, etc.) with the real state of the project as of 20 December 2026."

## Context and observed discrepancies

The repository is at `main` `8f8d031`. The library and bridge versions are `1.1.1` (tag `v1.1.1`, 2026-09-24). Since that tag, 37 merge commits have landed, including feature PRs #129, #130, #132–#138, #141–#144, the 000 code-and-math review (#165, #167–#169) and dependency updates. A first check against the repository already shows drift:

| Observed in documentation | Observed in the repository | Source |
| --- | --- | --- |
| `CHANGELOG.md` *Unreleased* does not mention composable unitaries, the OpenQASM linter or Trotter–Suzuki evolution | `UnitaryOperation`, `visualization/lint`, `TrotterEvolution` exist and are documented in `docs/api/quantum.md` and the manuals (PRs #142, #143, #144) | `CHANGELOG.md:6`, `src/main/java/org/aitan/jqapi/` |
| `CHANGELOG.md` *Unreleased* has blank lines splitting one *Added* list into three blocks | One *Added* section is expected per release | `CHANGELOG.md:8-30` |
| `README.md` requires Node 20.19+ | The Studio CI workflow runs Node 22; `package.json` declares no `engines` | `README.md:30`, `.github/workflows/web.yml:27` |
| The constitution lists `CONTRIBUTING.md` among documents to update "as applicable" | No `CONTRIBUTING.md` exists; the contribution guide is a README section, which the constitution's Governance section already names | `.specify/memory/constitution.md`, `README.md:236` |
| User-facing pages are named after issue numbers (`109-param-circuit.md`, `109-parametric.md`, `109-reuse-measurement.md`) and titled with `(#109)` | Other pages are named by topic | `docs/api/`, `docs/manual/` |
| `jqapi-web/README.md` refers to "Phase 2b" | Phase plans are historical working notes outside the published docs | `jqapi-web/README.md:28` |

These rows are evidence for the problem, not the complete audit. The audit in User Story 1 establishes the full list.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Know which documentation statements are wrong (Priority: P1)

A maintainer wants one reviewed list of every place where the published documentation disagrees with the repository as of 2026-12-20, so the corrections can be checked one by one.

**Why this priority**: No correction can be verified without a list of what was wrong and what the repository shows instead. The audit alone is useful even if no file is changed.

**Independent Test**: Give the audit to a reviewer who picks any five findings and confirms each against the cited file and line.

**Acceptance Scenarios**:

1. **Given** the documentation set defined in FR-001, **When** the audit is completed, **Then** each finding names the document and location, the documented statement, the observed repository fact with its source, and a disposition (correct, remove, keep as historical, defer, unverified or out of scope, the last four with a reason).
2. **Given** the six discrepancies in the context table, **When** the audit is completed, **Then** each one appears as a finding with a disposition.
3. **Given** a documented statement that cannot be confirmed or refuted from the repository, **When** it is audited, **Then** it is recorded as unverified with the check that would settle it, rather than silently kept or changed.

---

### User Story 2 - Learn what changed since 1.1.1 from the changelog (Priority: P1)

A library or Studio user reads `CHANGELOG.md` to find what is new, fixed or changed since release 1.1.1 and what they must do to migrate.

**Why this priority**: The changelog is the record that users and the constitution (principles I and VIII) rely on for accepted behavior changes, and it currently omits merged features.

**Independent Test**: Compare the *Unreleased* section with the list of user-facing PRs merged after `v1.1.1`; every such PR has an entry and no entry describes behavior that is absent.

**Acceptance Scenarios**:

1. **Given** the user-facing PRs merged after `v1.1.1` (for example #142 composable unitaries, #143 OpenQASM linter, #144 Trotter evolution), **When** a user reads *Unreleased*, **Then** each has an entry in the right category (Added, Changed, Fixed, Security).
2. **Given** an entry for a behavior change that rejects input previously accepted, **When** a user reads it, **Then** it states what is now rejected and how to migrate existing circuits or code.
3. **Given** a dependency-only update with no user-visible effect, **When** the changelog is reviewed, **Then** it is either omitted or grouped under one maintenance entry, consistent with earlier releases.

---

### User Story 3 - Install, build and run by following the README and manuals (Priority: P2)

A new user or contributor follows the README, `jqapi-web/README.md` and `docs/manual/` to install the library, run Studio and rebuild the engine, and every requirement, command and version they read is the one that works today.

**Why this priority**: Wrong requirements or commands block a first run. The pages are mostly correct, so this ranks below the missing changelog entries.

**Independent Test**: On a clean checkout, run each install, build and test command quoted in these pages with the stated tool versions; each succeeds or the page states the expected failure.

**Acceptance Scenarios**:

1. **Given** the README quick start, **When** a user installs the stated Java, Maven and Node versions and runs the quoted commands, **Then** the library installs and Studio starts.
2. **Given** any version stated in a page (library, Java, TeaVM, Maven, Node, frameworks), **When** it is compared with the build files and CI workflows, **Then** it matches or the page explains the difference (for example a minimum supported version below the CI version).
3. **Given** the feature overview in the README and the documentation indexes, **When** a user looks for a capability that exists in the library or Studio, **Then** it is listed and linked to its reference page.

---

### User Story 4 - Trust API reference examples and links (Priority: P2)

A developer copies a code example or follows a link in `docs/api/` or `docs/manual/` and it matches the current public API and resolves to an existing target.

**Why this priority**: Wrong examples cost users time and misrepresent the public contract, but they are only found by working through each page.

**Independent Test**: Resolve every relative link and anchor in the documentation set; check each documented public type and method name against the source.

**Acceptance Scenarios**:

1. **Given** a relative link or anchor in the documentation set, **When** it is resolved, **Then** the target file and heading exist.
2. **Given** a public class, method, bridge export, error code or JSON field named in the reference, **When** it is compared with the source, **Then** the name, parameters and documented exceptions match.
3. **Given** a public type in the core library or a bridge export, **When** a user searches the API index, **Then** it is listed, or the audit records why it is intentionally undocumented.

---

### User Story 5 - Navigate documentation by topic (Priority: P3)

A reader finds pages by topic rather than by internal issue number, and historical records are clearly marked as such.

**Why this priority**: This improves navigation but does not change the correctness of any statement.

**Independent Test**: Open the documentation indexes; every page title describes its topic and every dated record states the date and context it applies to.

**Acceptance Scenarios**:

1. **Given** a page whose file name or title is an issue number, **When** it is renamed or retitled, **Then** every link to it is updated and no link breaks.
2. **Given** a dated record (benchmarks, measurements, the Java 25 review), **When** a reader opens it, **Then** it states that its figures apply to the recorded date and commit, and is not presented as current behavior.

### Edge Cases

- A documented feature exists only in an unmerged branch or an untracked spec in `specs/001-010`: documentation describes only what is on `main`; planned features are not documented as available.
- The documentation and the code disagree and the code looks wrong: the audit records the defect for a separate fix and documents the observed behavior, marking the issue, instead of changing code under this feature.
- A command needs a tool that is unavailable locally (for example JDK 25 or Playwright browsers): the check is recorded as unexecuted, not as passed.
- Historical documents (`CHANGELOG` release sections, benchmark baselines, measurement records): their facts stay as recorded; only factual errors about their own date are corrected.
- Generated, ignored or tooling material (`jqapi-web/src/wasm/jqapi.js`, `docs/superpowers/`, `reports/`, `target/`, `AGENTS.md`, `CLAUDE.md`, `.specify/`): it is out of scope and is not edited.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: The documentation set in scope MUST be the tracked user- and contributor-facing Markdown files: `README.md`, `CHANGELOG.md`, `jqapi-web/README.md`, `docs/api/**`, `docs/manual/**`, `docs/benchmarks/**` and `docs/java-25-review.md`, plus public Javadoc summaries only where a documentation page quotes them.
- **FR-002**: The reference state MUST be `main` as of 2026-12-20 (commit `8f8d031` or a later commit named in the audit), including build files, CI workflows, public source and tests.
- **FR-003**: An audit MUST list every discrepancy found, with location, documented statement, observed fact and source, and disposition, as described in User Story 1.
- **FR-004**: `CHANGELOG.md` *Unreleased* MUST contain one entry for each user-facing change merged after `v1.1.1`, grouped once per category, with migration steps for each behavior change that rejects previously accepted input or changes output.
- **FR-005**: Released changelog sections MUST NOT be rewritten, except to correct a factual error, which the audit records.
- **FR-006**: Every version, tool requirement and command in the documentation set MUST match the build files and CI workflows, or state why it differs.
- **FR-007**: The README feature overview and the `docs/api` and `docs/manual` indexes MUST list every user-facing capability on `main` and link it to its reference page.
- **FR-008**: Every relative link and anchor in the documentation set MUST resolve.
- **FR-009**: Every public type, method, bridge export, error code and JSON field named in the documentation MUST exist with the documented signature and behavior.
- **FR-010**: Every executable example in the documentation set that is presented as runnable MUST be run or checked against current behavior; the audit records which were run and which were only reviewed.
- **FR-011**: References to a contribution guide MUST point to a document that exists.
- **FR-012**: Pages named or titled after issue numbers MUST be given topic names and titles, with all inbound links updated.
- **FR-013**: References to internal working phases or plans that readers cannot access MUST be removed or replaced with a description of the current behavior.
- **FR-014**: The feature MUST NOT change library, bridge or Studio behavior, the release version or released artifacts. A code defect found during the audit is recorded for a separate change.
- **FR-015**: Out-of-scope files listed in the edge cases MUST NOT be edited.

### Key Entities

- **Documentation set**: The files defined in FR-001, each with an audience (library user, Studio user, contributor) and a kind (reference, guide, changelog, historical record).
- **Discrepancy finding**: One documented statement compared with one repository fact; attributes are location, statement, observed fact, source and disposition.
- **Unreleased change**: A user-facing change merged after `v1.1.1`; attributes are PR, category, summary and migration note.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: 100% of the discrepancies in the context table and in the audit have a disposition, and every finding marked "correct" or "remove" is resolved.
- **SC-002**: 100% of user-facing PRs merged between `v1.1.1` and the reference commit have a changelog entry, checked against the merge history.
- **SC-003**: 0 broken relative links or anchors in the documentation set.
- **SC-004**: A reviewer sampling 10 documented API names, versions or commands finds 0 mismatches with the repository.
- **SC-005**: A new contributor can install the library and start Studio by following only the README, on the stated tool versions, without consulting the source or CI files.
- **SC-006**: Changes are limited to the documentation set and the feature directory `specs/011-align-project-docs/` for the audit and its supporting artifacts. The library, bridge and Studio test suites give the same results before and after.

## Assumptions

- "Real state" means what is merged on `main` on 2026-12-20; untracked specs `001`–`010` describe planned work and are not documented as available.
- No release is cut: the version stays `1.1.1` and new entries stay under *Unreleased*. Preparing release 1.2.0 is a separate decision.
- No document in the FR-001 set refers to `CONTRIBUTING.md`; the README *Contributing* section is the contribution guide. The constitution's mention of `CONTRIBUTING.md` is conditional ("as applicable") and its Governance section already points to the README guide, so no file is created and the constitution is not amended. FR-011 is satisfied within the documentation set.
- `AGENTS.md` and `CLAUDE.md` are ignored local tooling (`.gitignore:8-9`). `.specify/`, including the constitution, is tracked Spec Kit tooling but is not part of the FR-001 documentation set; changes to the constitution follow its own amendment process. Stale facts in these files (for example `AGENTS.md` lists Node 20+) are noted in the audit for the maintainer and not edited.
- Documentation stays in English, per the project coding standards.
- Per constitution principle VI, this documentation-only change is verified by checking the affected examples, links and instructions rather than by new production tests.
