# Claude instructions for Race Day Dreams

Follow [AGENTS.md](AGENTS.md) in full. In particular, the section "AI development sessions —
permanent owner rules" is mandatory for every Claude session:

- one development session, one implementation piece, one actively developed PR;
- never spawn agents, sub-agents, background workers or another session;
- stop after each approved piece and wait for explicit approval;
- never merge without the owner's explicit approval.

Testing, evidence reuse, the release gate, release reports and whole-product assurance follow [docs/TESTING_AND_ASSURANCE.md](docs/TESTING_AND_ASSURANCE.md), the only authority. Test intelligently, not
repetitively. A skipped job is never a passed test. Preserve enforced gates.

Current training-programme work and its handoff: [docs/TRAINING_PROGRAMME_PLAN.md](docs/TRAINING_PROGRAMME_PLAN.md).

Screens, routes and data changes follow "Assurance of screens, routes and data" in AGENTS.md. Remediation backlog: [docs/post-0.35-comprehensive-product-audit/FINDINGS.md](docs/post-0.35-comprehensive-product-audit/FINDINGS.md).
