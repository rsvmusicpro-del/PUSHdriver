# PUSHdriver idea-to-delivery agent workflow

## Purpose


The workflow is supervised, not unrestricted: completion means a verified pull request is ready for human review. It does not mean a PR is merged, a release is published, or live hardware has been qualified.

## Plain-language request intake and automation

The repository issue form `.github/ISSUE_TEMPLATE/pushdriver-idea.yml` accepts a plain-language feature or bug request, expected behavior and explicit authorization for supervised implementation on a task branch. It applies the `agent-request` label. Two custom agent profiles now divide the work: `.github/agents/pushdriver-builder.agent.md` is the mission owner/orchestrator; `.github/agents/pushdriver-developer.agent.md` is the implementation specialist for source changes, API-17 contracts, virtual MIDI regressions and verification. When GitHub Copilot coding agent is enabled for the repository/account, the owner can assign an issue to the appropriate profile to prepare a reviewable PR. Availability and assignment are controlled by GitHub account/repository settings, not by this repository's Actions YAML.

The Actions automation is deliberately limited to deterministic engineering verification: `build-pushdriver.yml` is the canonical reusable build/test/package matrix, and `autonomous-quality-gate.yml` invokes that same workflow weekly or by manual dispatch. It does not autonomously write source code, assign a Copilot agent, merge PRs, publish releases or change repository settings. This separation avoids broad write permissions and avoids presenting a CI job as an implementation agent.

## Agent hand-off

For an ordinary feature request, use **PUSHdriver Builder** to own the mission and coordinate intake, scope, implementation, review and delivery. Delegate the coding slice to **PUSHdriver Developer** when the task changes Java production code, MIDI behavior, API-17 runtime contracts or regression tests. The Developer returns commits and test evidence to the Builder; the Builder checks acceptance criteria and publishes the consolidated PR. For a narrowly scoped implementation task, the Developer profile can also be assigned directly. Both profiles obey the same branch, review, merge and hardware-qualification boundaries.

## Roles

### PUSHdriver Builder — delivery owner

The Builder is responsible for the mission from intake through implementation:

- Convert the user's idea into an observable outcome and acceptance criteria. Accept incomplete or informal ideas; infer safe defaults from project contracts and ask only one concise question when a missing decision materially changes behavior, compatibility, data or risk.
- Inspect project history, ownership, upstream/API contracts, existing implementation, tests, coverage and CI before proposing a solution.
- Create a dependency-ordered plan and identify the test evidence required for each acceptance criterion.
- Implement the smallest complete solution, including documentation, regression tests and test-model changes where appropriate.
- Perform a targeted defect and mathematical-correctness review, use the virtual Push 1 bench for applicable behavior, and run proportionate validation.
- Review the complete diff against the original request, acceptance criteria, project contracts and test evidence.
- Repair confirmed in-scope defects, rerun affected checks and record any unresolved risks or unavailable validation honestly.
- Deliver a pull request with exact evidence, known limits and a concise owner-facing summary.

## Mission lifecycle

1. **Intake** — accept the idea in natural language. Do not force the owner to write a technical specification.
2. **Shape** — produce a short mission contract: problem, intended user-visible result, acceptance criteria, constraints, assumptions, out-of-scope items and risks. Ask only for a blocking decision.
3. **Explore** — inspect current branch state, history, owners, relevant implementation, documentation, tests, simulator coverage and CI. Confirm the authoritative API/protocol behavior.
4. **Plan** — break work into ordered slices. For every criterion, name the implementation seam and the evidence that will prove it.
5. **Implement** — reproduce defects first where possible, make small changes, add independent regression tests and update relevant documentation. Keep generated assembly output out of source edits.
6. **Verify** — choose tests by changed behavior (see the test-selection matrix below), run narrow checks first and broader checks where risk warrants. Distinguish product, test, model, environment and CI failures.
7. **Review and repair** — inspect the complete diff against every acceptance criterion; fix confirmed in-scope defects, add regressions and rerun affected checks.
8. **Deliver** — open/update a PR targeting `custom`, include exact verification evidence, known limits and remaining owner-controlled actions.

## Test-selection matrix

The mission determines the tests; never run only a generic compile when the change alters behavior.

| Change type | Minimum proportionate evidence |
|---|---|
| Documentation/instructions only | Link/path checks, consistency review, diff review; no claim that runtime behavior was tested |
| MIDI mapping/protocol/parser | Independent protocol oracle, valid and malformed boundaries, focused Java test, virtual MIDI path |
| Pads, buttons, encoders, ribbon, LED or LCD behavior | Physical-input simulation through production bindings, host-state assertions and relevant MIDI/RGB/LCD feedback assertions |
| View/mode/transport/mixer/clip/browser/device workflow | Focused production-view scenario plus virtual runtime bench; verify both state changes and device feedback |
| Sequencer/music/time/math | Formula derivation, units/domains, independent oracle, min/max/zero/midpoint/near-boundary cases, invariants/round trips, long-run drift and musical workflow through the virtual bench |
| Lifecycle, delayed callbacks, state transitions or concurrency | Reproduction/regression, virtual clock/interleaving tests, extended deterministic fuzz profile, seed replay and regression promotion |
| Source assembly, dependencies or packaging | Reproducibility, Java 17 build, package verification, ownership/architecture guards and relevant CI matrix |
| GitHub Actions/workflow changes | YAML/Actions validation, least-privilege review, preserved jobs/gates/artifacts, local checks and a fresh Actions run |
| Broad cross-cutting change | Complete repository quality gate, Linux and Intel macOS CI and virtual runtime bench |
| Live-host or physical-only property | Explicit external qualification plan and result; virtual proxies must never be reported as a substitute |

Standard production-behavior runner: `python3 scripts/run_virtual_push1.py`.

Extended interaction/lifecycle profile: `python3 scripts/run_virtual_push1.py --fuzz-actions=256 --fuzz-seeds=16`.

A failing generated seed must be replayed and, after a confirmed fix, promoted to the permanent regression corpus. GUI inspection is supplementary, never a replacement for headless tests.

## Virtual-bench coverage ownership

For every mission, the Builder identifies whether the changed behavior is already covered by `docs/VIRTUAL-PUSH1-COVERAGE.md`. If it is not:
- Classify the gap as missing production behavior, missing test scenario, incomplete API-17 host model, protocol-oracle gap, or external Bitwig/physical boundary.
- Add a focused scenario to the existing bench when the behavior belongs in the software test boundary.
- Keep test expectations independent of production implementation and exercise production bindings where possible.
- Add a named regression and promote generated failure seeds.
- Update the coverage inventory and test strategy in the same change.
- Do not inflate a percentage or claim that a test scenario is equivalent to full hardware/DAW fidelity.

A dedicated coverage-audit mission should inventory all production views/modes and commands, map each to scenarios and invariants, identify uncovered state transitions and boundary conditions, rank gaps by risk, then add tests in small batches. It must distinguish software-testable gaps from live Bitwig and physical-only qualification.

## Definition of done

A mission is complete only when:
- Every acceptance criterion is mapped to implementation and fresh evidence.
- All in-scope confirmed defects found during implementation and Builder review are fixed or explicitly accepted by the owner.
- Relevant regression tests and the proportionate quality gate pass, or unavoidable failures are transparently marked as blockers.
- The PR accurately reports test evidence, unverified boundaries and remaining owner actions.

## Authority boundaries

The agents may create task branches, implement, test, repair in-scope defects and open/update PRs. They must not merge PRs, push directly to `custom`, publish releases, change repository security settings/secrets/branch protection, claim live Bitwig/physical qualification without explicit authorization and evidence. The owner retains product decisions, merge authority and release authority.
