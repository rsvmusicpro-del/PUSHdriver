# Mandatory virtual Push 1 regression gate

Every evolution intended for `custom` must pass the complete virtual Push 1 bench before it can be merged.

## What CI already enforces

`.github/workflows/build-pushdriver.yml` is triggered by every push to `custom`, every pull request targeting `custom`, manual dispatch and reusable-workflow calls. It has no path filters, so a documentation-only or source-only change still triggers the workflow. `.github/workflows/autonomous-quality-gate.yml` is a second entry point: it invokes the same reusable Linux + Intel macOS matrix weekly (Monday 04:23 UTC) and on manual dispatch. It does not duplicate test commands or grant write permissions.

The required aggregate check is the `quality-gate` job. It depends on both platform jobs and fails unless both are successful:

- Both platform jobs call the same repository-owned entry point: `python3 scripts/run_virtual_push1.py --fuzz-actions=256 --fuzz-seeds=16`.
- That runner owns the ordered checks: Python regression tests, Push 1 LED/palette/menu guards, build-ownership, source-ownership and engine-architecture guards, source assembly and reproducibility, Java 17/Maven package build, Push 1-only package verification, and the virtual runtime/fuzz/interleaving suite. The workflow no longer maintains a second copy of this command sequence.
- `build`: runs the complete gate, verifies the downloaded-extension checksum sidecar and publishes the `.bwextension` artifact.
- `macos-intel-validation`: runs the identical complete gate on Intel macOS to validate the platform toolchain and package.
- `quality-gate`: succeeds only when both jobs succeed.

The exact local command for the full CI profile is:

```bash
python3 scripts/run_virtual_push1.py --fuzz-actions=256 --fuzz-seeds=16
```

The default local command is also supported:

```bash
python3 scripts/run_virtual_push1.py
```

At present, the Java runtime defaults are 256 generated actions across 16 rotating seeds, so the default local run and the explicit CI profile use the same fuzz scale. CI passes the values explicitly to make that contract visible and resistant to accidental default drift. Do not weaken, skip or replace `scripts/test_push1_extension.py` with a compile-only check. A change to the virtual model or its tests must itself pass the complete CI profile before merge.

The Device/Browser row contract is checked at two levels: the Java runtime suite sends real virtual MIDI taps through the production bindings to verify the native Ableton row roles (top-row selectors, bottom-row Device actions, parameter-page selection, Chains selection and Browser navigation); the Python guard prevents a second Device-family implementation from silently reintroducing the reversed row mapping or RGB/blink identifiers on the static selector row. The runtime also explicitly rejects Push 1 blink opcodes from all eight Device selector LEDs.

The runtime suite also checks the pinned DrivenByMoss 300 ms button long-press boundary using virtual time, then executes 16 reproducible generated seeds plus every unique seed in `tests/scenarios/fuzz-seeds.txt` across every packaged view, with 256 actions per view/seed scenario. The CI matrix therefore executes at least 240 view/seed scenarios and 61,440 mixed actions. The generator now includes rapid mode/command bursts, host-driven track changes interleaved with pending view/command callbacks, and drains pending host callbacks at varied virtual-time boundaries (1, 8, 73 and 100 ms) to exercise stale and delayed callback interleavings across every packaged view. A separate eight-producer MIDI ingress stress sends 32,768 unique short messages through the virtual callback boundary and asserts no loss, duplicates or callback overlap. The first extended run also corrected a virtual-host contract mismatch: the test double had returned the global 64-scene bank from ITrackBank.getSceneBank() instead of the eight-slot clip-launcher page, causing impossible LCD row indices. The global scene bank and per-track slot page are now modeled separately. The local runner accepts `--fuzz-actions` and `--fuzz-seeds` to tune the duration. Failures report the seed, view and complete action trace, write a local report under `target/push1-failures/`, and are automatically uploaded as a CI artifact on either platform; fixed failures are promoted with `python3 scripts/promote_push1_regression.py SEED --reason '...'` and then run on every subsequent local and CI execution. The promotion helper has its own Python unit tests in CI. See `docs/VIRTUAL-PUSH1-TEST-STRATEGY.md` for the evidence layers, external references and staged roadmap.

## Required GitHub repository setting

A workflow running on pushes and pull requests is not, by itself, a merge lock. GitHub must be configured to require the aggregate check for branch `custom`.

In repository **Settings → Branches → Add branch protection rule** (or an equivalent repository ruleset), configure:

1. Branch name pattern: `custom`.
2. Require a pull request before merging.
3. Require status checks to pass before merging.
4. Select the exact check named `quality-gate` from **Build PUSHdriver**.
5. Do not allow administrators or other roles to bypass the rule if the intention is that every evolution must pass the bench.
6. Disable force pushes and branch deletion for this rule.

After saving, verify that GitHub reports the `custom` branch as protected and that a test pull request cannot merge before `quality-gate` succeeds.

## Current enforcement status

The workflow runs on every push and pull request to `custom`. The branch metadata reports `protected: true`, and the active repository ruleset `protection` (ID `27227660`) applies to the default branch. Its retrieved configuration confirms:

- Pull requests are required before merging.
- `quality-gate` is a required status check with strict up-to-date enforcement.
- Branch deletion and non-fast-forward updates are blocked.
- No bypass actors are configured, and the connected account reports `current_user_can_bypass: never`.
- Merge, squash and rebase are the allowed merge methods.

The detailed branch-protection endpoint returns HTTP 403 to the connected integration, but the repository ruleset endpoint is readable and provides the enforcement configuration above. The ruleset does not require an approving review (`required_approving_review_count: 0`); it enforces PR-based changes and the `quality-gate` check, not an additional human-approval count.


## Why this gate is necessary

The former guard checked only three named Device-family files in one override directory. It did not inventory every project override or the upstream files modified directly by the assembly script. The virtual bench exercised production MIDI bindings but did not independently enforce implementation ownership; tests could therefore confirm a self-consistent but incorrect mapping.

The build-ownership gate ensures the Maven project identity, dependency selection and Bitwig assembly descriptor are maintained by PUSHdriver rather than copied from DrivenByMoss. The source-ownership gate makes the upstream/project source boundary explicit. The DeviceParamsMode-specific In/Out methods and DeviceBrowserMode filter-column navigation methods have been removed. Push 1 In/Out now delegates to upstream item/page methods; DeviceBrowserMode remains the sole upstream class with only defensive Bitwig empty-bank guards.


The quality gate also verifies the physical In/Out contract end-to-end: CC62 is In/next and CC63 is Out/previous, including setup labels, command delegation, virtual-device constants, hardware documentation and isolated runtime assertions.


## Downloaded artifact integrity

The Linux build creates `dist/PUSHdriver.bwextension.sha256` immediately after packaging and verifies it with `sha256sum --check` before upload. The `PUSHdriver-bwextension` artifact contains both the installable `.bwextension` file and its SHA-256 sidecar. After downloading both files into the same directory, verify the package before installation:

```bash
sha256sum --check PUSHdriver.bwextension.sha256
```

A successful check confirms that the downloaded extension bytes match the checksum produced by the CI build; it does not replace the Push 1-only package verifier or live Bitwig/hardware qualification.
