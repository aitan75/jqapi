# Documentation contract

What readers of the documentation set can rely on after this feature. Each rule cites the requirement it implements and the quickstart check that verifies it.

| # | Rule | Requirement | Check |
| --- | --- | --- | --- |
| C1 | Every relative link and heading anchor in the documentation set resolves. | FR-008 | [V1](../quickstart.md#v1-links-and-anchors) |
| C2 | Every library, tool and framework version stated matches the POMs, `jqapi-web/package.json`, the lockfile or the CI workflows, or the text explains the difference. Both READMEs identify the Node.js range for starting or building Studio, the range for the full development suite, and the CI major. | FR-006 | [V2](../quickstart.md#v2-versions) |
| C3 | Every command shown as runnable works as written on the stated tool versions, or the page states its expected failure. | FR-010 | [V3](../quickstart.md#v3-commands-and-examples) |
| C4 | Every public type, method, bridge export, error code and JSON field named exists with the documented signature. The API index lists user-reachable public types and bridge exports. The audit gives a reason for each intentionally unlisted type. | FR-009, FR-007 | [V4](../quickstart.md#v4-api-names) |
| C5 | `CHANGELOG.md` *Unreleased* has one heading per category, in the order Added, Changed, Fixed, Security, and an entry for each user-facing PR merged after `v1.1.1`. Behavior changes that reject earlier input or change output include migration steps. | FR-004 | [V5](../quickstart.md#v5-changelog) |
| C6 | Released changelog sections match their tagged text, except corrections recorded in the audit. | FR-005 | [V5](../quickstart.md#v5-changelog) |
| C7 | Page file names and titles describe topics; no page is named or titled after an issue number or an internal phase. | FR-012, FR-013 | [V6](../quickstart.md#v6-names-and-scope) |
| C8 | Only files in the documentation set and this feature directory change. | FR-014, FR-015, SC-006 | [V6](../quickstart.md#v6-names-and-scope) |

## Changelog entry shape

```markdown
### Added

- <What users can now do>, with the public entry point in backticks.

### Fixed

- <Observed defect> no longer <effect>. <If input is now rejected: what is rejected and how to migrate.>
```

Matches the style of the existing 1.1.0 and 1.1.1 sections. Omit parenthesized issue and PR numbers throughout *Unreleased*, following the style of the existing 1.1.0 and 1.1.1 sections. Record the PR-to-entry mapping in the audit or research.
