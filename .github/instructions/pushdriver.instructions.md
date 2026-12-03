---
applyTo: "**"
---

# PUSHdriver repository-wide engineering instructions

These instructions apply to all current and future code, scripts, tests, docs, build files and workflows.

## Source of truth
- Read `docs/PROJECT-CONTEXT.md` and relevant architecture/quality docs before changes.
- Treat `UPSTREAM.md`, `.gitmodules`, pinned DrivenByMoss 19.2.2 source commit `013620c1330cdcf896e96ef8fdc8a2123e4fce6a`, Bitwig Extension API 17 contracts, current callers, assembly scripts and tests as authoritative.
- Verify API symbols and behavior in the checked-out source. General model knowledge is secondary; do not invent APIs, MIDI semantics, physical measurements or undocumented host behavior.
- If project references conflict, cite exact files/symbols and stop before risky changes.

## Architecture and compatibility
- Target Push 1, Bitwig Studio 4.3.10, API 17 and Java 17.
- Preserve the upstream pin. Treat `scripts/prepare_push1.py` as source assembly authority; do not hand-edit generated files.
- Respect `docs/ARCHITECTURE-OWNERSHIP.md`, `docs/SOURCE-OWNERSHIP.md`, exact allowlists and architecture guards. Do not add duplicate Device/Chains/Browser modes, shadow classes, duplicate FQCNs, parallel DAW state or competing MIDI/LED/LCD owners.
- Preserve MIDI mappings, physical row semantics, Push 1 RGB palette, LCD SysEx, glyphs and 4x68 layout.
- Keep the virtual bench independent of physical Push hardware and live Bitwig. Explicitly distinguish virtual proxy evidence from physical qualification.

## Bug detection and repair
- Include targeted bug detection in every task; perform systematic audit when requested.
- Check MIDI/SysEx boundaries, LED/LCD geometry and payloads, navigation and sequencer behavior, lifecycle/callback races, stale references, source ownership/assembly reproducibility, build/package integrity and security.
- Verify findings against callers, project contracts and independent expected behavior. Report severity, confidence, location, trigger, impact and reproduction evidence. Add regression tests for confirmed fixes.
- Fix safe in-scope defects; separate unrelated, uncertain, destructive or contract-changing findings for owner review.

## Autonomous workflow conflict repair
- Agents may resolve workflow-file merge conflicts and clear GitHub Actions definition/wiring defects on their own task branches.
- Inspect both conflict sides, related workflow contracts and actual Actions logs. Distinguish workflow defects from genuine build/test failures.
- Preserve Linux + Intel macOS jobs, all static guards, Python/Java/runtime/fuzz/package checks, artifacts and aggregate `quality-gate`. Never remove/disable checks or weaken assertions to obtain green CI.
- Preserve least-privilege permissions. No secret exposure, broad permission grants or suppression of failures.
- Changes to secrets, repository settings, branch protection, environment approvals, security permissions or release/deployment policy require owner approval.
- Validate YAML/Actions structure, run available local checks and verify with fresh CI. State clearly if unverified. PRs changing workflows must include a Workflow repair report.

## Supervised delivery
- Work only on short-lived `agent/pushdriver-*` branches and open PRs targeting `custom`; never commit directly to `custom`.
- Agents may plan, implement, test, audit and prepare packages. They may not merge PRs, publish releases, change repository security settings or install/test on physical hardware without separate explicit authorization.
- PRs include source references, behavior/ownership rationale, bug review, tests, CI evidence and known limitations.
