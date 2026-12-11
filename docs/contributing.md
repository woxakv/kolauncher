# Contributing

```mermaid
flowchart LR
    Issue[GitHub issue<br/>needs-triage] --> Ready[ready-for-agent / ready-for-human]
    Ready --> Branch[Branch + tests]
    Branch --> PR[Pull request]
    PR --> Merge
    Branch -.big decision.-> ADR[ADR in docs/adr]
    Branch -.new term.-> Gloss[GLOSSARY.md]
```

- **Language**: use the terms in GLOSSARY.md in code, UI text and docs.
- **Decisions**: hard-to-reverse, surprising, trade-off choices get an ADR in docs/adr.
- **Issues**: tracked in GitHub Issues through `gh`; see agents/issue-tracker.md.
  Labels: needs-triage, needs-info, ready-for-agent, ready-for-human, wontfix
  (triage labels).
- **Commits and PRs**: small, one change each, tests with the code. A PR body has a Summary
  (diagram or tree), Evidence (before and after) and Merge Danger (door and blast radius).
- **Changelog and QA**: user-visible changes go in [CHANGELOG.md](../CHANGELOG.md); manual checks
  in QA.md.
- **Public mirror**: this repo is private; releases are copied to a public mirror with curated
  history (ADR 0004). Nothing public may name the
  private account.
- **Licence**: GPLv3 (ADR 0001). Launcher features derive from
  [Olauncher](https://github.com/tanujnotes/Olauncher).
