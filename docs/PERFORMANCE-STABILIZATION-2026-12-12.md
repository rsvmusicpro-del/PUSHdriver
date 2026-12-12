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

## First-slice measurement (Linux CI)

- Updated PR head: `fc9f227dd9be0e9b1645bffc878bd1aa3649c07d`.
- Linux quality gate: passed, including Python tests, post-assembly dependency scan, Java build, package verifier, feature contract audit and full virtual runtime/fuzz bench.
- Packaged Java classes: 681 (down from 2,103; the removed 1,422 classes were from the unused chooser/JNA dependency chain).
- Uploaded Actions artifact ZIP: 2,698,736 bytes, compared with the baseline Actions artifact ZIP of 5,695,497 bytes.
- Reduction in the identically named Actions artifact: 2,996,761 bytes (52.62%). These are GitHub Actions artifact-container sizes, not raw `.bwextension` file sizes.
- Maven Shade output no longer reports `nativefilechooser`, `jna` or `jna-platform` as included artifacts.
- The package verifier confirms Push 1-only classes/resources and no unresolved class dependencies.
- The verifier's new raw package metric on Linux was 2,827,061 bytes before separating the manual PDF.

## Change 2 — keep documentation outside the runtime JAR

The 1,755,486-byte upstream manual PDF had no Java runtime references. It was being copied into `src/main/resources`, causing it to inflate the installable extension even though it is documentation rather than runtime data.

The assembly process now copies the exact pinned PDF to the distribution root. The existing Bitwig distribution ZIP includes it there, and CI publishes a separate `PUSHdriver-manual` artifact with a SHA-256 sidecar. The runtime package verifier rejects the PDF inside the JAR and verifies that the distribution ZIP contains the exact upstream PDF. The source vendor snapshot remains unchanged.

### Measurement after documentation separation (Linux CI)

- Raw installable JAR: 1,265,368 bytes.
- Package: 681 classes, 813 entries, 127,736 uncompressed resource bytes.
- GitHub Actions extension artifact ZIP: 1,136,531 bytes.
- Separate manual artifact ZIP: 1,566,185 bytes.
- The extension-only Actions artifact is 80.04% smaller than the original 5,695,497-byte Actions artifact. The manual remains available as a separate verified download.
- Python tests, full virtual Push 1 runtime/fuzz bench, feature audit, package verification, distribution-manual verification and Linux build all passed.

Intel macOS validation for the latest manual-separation revision is still running. No live hardware timing or CPU measurement has been made.

## Measurement discipline

Do not infer CPU/latency improvements from package size. Runtime performance changes require before/after measurements using the same virtual workload or a repeatable physical Bitwig 4.3.10 + Push 1 capture. The raw `.bwextension` size should be reported separately if extracted from the downloaded artifact.

## Deferred candidates

- The 8,192 possible note reads in a Poly Sequencer full-grid refresh remain unchanged. A cache without reliable API-17 invalidation risks stale note display.
- SysEx output is not coalesced or dropped; this could leave stale LCD/LED state or change controller responsiveness.
- No controller modes, views, resource families, or upstream framework packages are removed based only on package-size heuristics.
