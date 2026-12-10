# PUSHdriver execution baseline — 2026-12-10

## Purpose

Record the evidence-backed starting point for the Push 1 / Bitwig Studio 4.3.10 / Extension API 17 work. This is an audit checkpoint, not a claim that the product has passed live-host or physical-hardware qualification.

## Repository baseline

- Repository: `rsvmusicpro-del/PUSHdriver`
- Integration branch: `custom`
- Audited head: `e1f203c4ce7cdd35e3a5b384564a89d23879f78b`
- Audited upstream pin: DrivenByMoss 19.2.2, commit `013620c1330cdcf896e96ef8fdc8a2123e4fce6a`
- Target: original Ableton Push 1, Bitwig Studio 4.3.10, Controller Extension API 17, Java 17.
- Source assembly: `scripts/prepare_push1.py`, project overrides under `overrides/java/`, upstream source in the `upstream/` submodule.

## Evidence already present

The current branch already contains substantial implementation and project governance:

- Push 1-only package assembly and package verification.
- Push 1 MIDI protocol, hardware bindings, LED/RGB feedback and four-module LCD support.
- Session, scenes, transport, mixer, Browser, Device, Note, Drum, Classic Sequencer and Poly Sequencer workflows.
- A virtual Push 1 device, MIDI bench, API-17 host collaborators and runtime scenarios.
- Source ownership and patch allowlists, feature traceability, user manual, hardware and mathematical contracts.
- Linux and Intel macOS CI, with an aggregate `quality-gate`.

The authoritative current feature crosswalk is `docs/FEATURE-TRACEABILITY.md`. The current capability boundary is `docs/BITWIG-4.3.10-API17-CAPABILITY-AUDIT.md`. Do not replace these with an unverified second inventory.

## Latest CI evidence at audit time

Workflow run `48520339287`, for the current `custom` head `e1f203c4ce7cdd35e3a5b384564a89d23879f78b`, completed successfully on 2026-12-10:

- Linux `build`: success; Intel macOS validation: success; aggregate `quality-gate`: success.
- The full runner passed Python regressions, source/architecture/LED/menu guards, reproducible assembly, Java 17/Maven package build, package verification and the virtual runtime/fuzz suite.
- Runtime evidence: 224 view/seed scenarios, 57,344 mixed actions, plus 32,768 concurrent MIDI ingress messages with no loss, duplicates or callback overlap.
- Package verification: 2,100 classes; Push 1-only entry point; complete resources; no unresolved class dependencies.
- Uploaded `PUSHdriver.bwextension` artifact: 5,684,409 bytes. The uploaded API-17 inventory records 283 public types, 240 interfaces, 4,810 public methods and 135 public fields/constants; manifest SHA-256 `c32c98f840df124fcf01613402397cafb67d966c894205d5d7ed450da99781da`.

This is CI/package evidence only. It is not a local independent rebuild, a live Bitwig 4.3.10 test, or a physical Push 1 test.

## Functional and technical caveats

1. The API-17 capability audit explicitly says it is not a complete conformance test of every public API-17 symbol. Its runtime collaborators are deterministic proxies and can return Java defaults for unmodelled calls.
2. Live Bitwig scheduler/model behavior, real Browser catalogues, plugin-specific device graphs, native USB-MIDI discovery and physical pad/pressure/LCD behavior remain external qualification items.
3. Device actions are capability-dependent; do not infer universal support from the presence of a menu item.
4. The architecture documentation identifies a remaining observer-lifecycle concern in the upstream Poly Sequencer: the pinned API-17 surface does not expose a matching unregister operation for the installed note observer.
5. The existing project-owned sequencer view overlays can drift from upstream and remain subject to exact ownership allowlists and production-path regression tests.
6. In/Out behavior and Device Chains navigation have documented constraints; use the feature traceability matrix rather than claiming Ableton parity by assumption.

## Packaging license-notice correction

The audit found that the source assembly copied the upstream Java/resource tree but did not explicitly place the upstream LGPL license text, the GPL-3.0 text referenced by LGPL-3.0 combined-work terms, or a framework attribution notice into the resulting extension archive. The implementation branch now copies these three files into the JAR's `META-INF/` directory and the extension test checks their presence and key contents. This is a packaging-notice safeguard, not a legal opinion or a complete LGPL compliance determination. The corresponding source, modification, relinking and installation-information obligations still require a release-level review.

## Provenance and licensing

The build assembles and distributes compiled code derived from the pinned DrivenByMoss source. Therefore the package is independent of a separately installed DrivenByMoss extension at runtime, but it is not independent of DrivenByMoss source provenance. The repository records LGPL-3.0 as the upstream license. Before any release, verify that the distributed binary, corresponding source, notices, modifications and relinking/replacement obligations satisfy the applicable LGPL-3.0 terms. Do not remove upstream notices or imply that the inherited framework was independently authored.

## Work execution and agent availability

The repository contains agent role definitions and workflow instructions under `.github/agents/` and `.github/instructions/`. In this execution environment, GitHub repository read/write, branch, PR and workflow-result tools are available. No tool that actually launches independent coding agents or parallel remote workspaces is exposed. Consequently, no agents are claimed to have been launched; reviews performed here must be described as direct repository/tool inspection unless a real agent execution mechanism becomes available.

## Recommended next engineering gates

1. Preserve `custom` and its upstream pin; do not upgrade DrivenByMoss as part of unrelated feature work.
2. Verify the complete license/notice/source-distribution obligations for the exact assembled package.
3. Reconcile every manual feature with `docs/FEATURE-TRACEABILITY.md`; close documented-only and partial gaps only when API-17 evidence supports them.
4. Expand the API-17 simulator with fail-fast detection of unmodelled calls for the production call paths exercised by PUSHdriver; do not describe this as complete API emulation.
5. Resolve or formally bound the Poly Sequencer observer lifetime issue without inventing an API-17 unregister method.
6. Keep Linux/macOS quality gates mandatory for every code PR.
7. Perform and record a live Bitwig Studio 4.3.10 + original Push 1 acceptance session before declaring the extension fully qualified.

## Acceptance language

Use these labels consistently:

- **Implemented**: production source path exists.
- **Covered in virtual CI**: the named production path is exercised by the virtual bench.
- **Packaged**: the workflow produced the `.bwextension` artifact.
- **Live-host qualified**: tested in Bitwig Studio 4.3.10 itself.
- **Hardware qualified**: tested on an original physical Push 1.

Only the final two labels establish the actual host/hardware behavior requested for release.
