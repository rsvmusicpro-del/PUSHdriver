# PUSHdriver stabilization and optimization pass — 2026-12-12

## Non-negotiable behavior contract

This pass is behavior-preserving. It must not remove Push 1 controls, note views, Arrangement or Launcher editing, automation, Note Repeat, transport, mixer, device navigation, browser workflows, MIDI mappings, LED/LCD output, settings, or Bitwig API 17 compatibility. The pinned DrivenByMoss vendor snapshot and its source hashes are immutable.

## Baseline

- Baseline branch: \`custom\`, commit \`c6a3d9c1e73a48174d7ee95c6f6fe97dbe8657dc\`.
- Baseline CI: run \`49009050968\`, Linux, Intel macOS and aggregate quality gate all successful.
- Baseline feature audit: 2,103 packaged Java classes; Push 1-only verifier passed.
- The uploaded GitHub Actions artifact ZIP was 5,695,497 bytes. This is the Actions ZIP container size, **not** the raw \`.bwextension\` size.
- Maven Shade logs showed the runtime package including \`nativefilechooser:1.3.1\`, \`jna:5.13.0\` and \`jna-platform:5.13.0\`.
- PUSHdriver's assembled Java sources and service descriptors have no known direct use of NativeFileChooser or JNA. This is now checked explicitly after source assembly and again at package verification.

## Change 1 — remove unused native file chooser dependency

The project POM no longer declares \`de.mossgrabers:nativefilechooser:1.3.1\`. Its only dependency path brought JNA and JNA Platform into the shaded extension. The Push 1 source tree has no direct references to NativeFileChooser or \`com.sun.jna\`; the build now fails if either appears in assembled Java sources or service descriptors.

The package verifier also rejects \`de/mossgrabers/nativefilechooser/\` and \`com/sun/jna/\` entries. The build-ownership guard prevents the dependency from being reintroduced as a direct Maven dependency.

This change does not remove a Push 1 mode or controller function. The pinned upstream local Maven cache is intentionally untouched: it remains a byte-for-byte source/provenance snapshot, but the unused artifacts are no longer resolved or shaded into the runtime extension.

## Verification required

- Python regression suite, including dependency-guard tests.
- Runtime source dependency scan after \`prepare_push1.py\`.
- Maven Java 17 build and Shade output inspection.
- Push 1 package verifier: all feature classes/resources present, no unresolved dependencies, no NativeFileChooser/JNA classes.
- Full virtual Push 1 runtime, concurrency and deterministic fuzz suite.
- Linux and Intel macOS CI plus the aggregate \`quality-gate\`.

## Measurement discipline

The raw extension size and class count after this change must be taken from the fresh CI build. Do not claim a percentage reduction from the Actions artifact ZIP size, and do not infer CPU/latency improvements from package size. Runtime performance changes require before/after measurements using the same virtual workload or a repeatable physical Bitwig 4.3.10 + Push 1 capture.

## Deferred candidates

- The 1.76 MB upstream manual PDF is copied into the runtime JAR as a resource. It is not referenced by assembled Java source, but it is retained in this pass until the distribution/help contract is verified and a separate change can preserve the manual outside the installable runtime package.
- The 8,192 possible note reads in a Poly Sequencer full-grid refresh remain unchanged. A cache without reliable API-17 invalidation risks stale note display.
- SysEx output is not coalesced or dropped; this could leave stale LCD/LED state or change controller responsiveness.
- No controller modes, views, resource families, or upstream framework packages are removed based only on package-size heuristics.
