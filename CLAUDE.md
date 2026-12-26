# Claude instructions for Race Day Dreams

Follow [AGENTS.md](AGENTS.md) in full. In particular, the section "AI development sessions —
permanent owner rules" is mandatory for every Claude session:

- one development session, one implementation piece, one actively developed PR;
- never spawn agents, sub-agents, background workers or another session;
- stop after each approved piece and wait for explicit approval;
- never merge without the owner's explicit approval.

Apply the permanent risk-based validation and evidence-reuse policy in AGENTS.md and docs/DEVELOPMENT_WORKFLOW.md to every task. A merge alone does not invalidate successful equivalent test evidence; native iOS simulator tests are required only for changes affecting iOS functionality. Build once, verify and promote: `main` reuses equivalent release files from the pull request and rebuilds only what it cannot prove. Preserve enforced gates until safely updated.

Current training-programme work and its handoff: [docs/TRAINING_PROGRAMME_PLAN.md](docs/TRAINING_PROGRAMME_PLAN.md).

Screens, routes and data changes follow "Assurance of screens, routes and data" in AGENTS.md. Remediation backlog: [docs/post-0.35-comprehensive-product-audit/FINDINGS.md](docs/post-0.35-comprehensive-product-audit/FINDINGS.md).
