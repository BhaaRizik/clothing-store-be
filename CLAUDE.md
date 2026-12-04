# CLAUDE.md — Clothing Store

## Project context
`PROJECT.md` is the source of truth for product scope, stack, architecture, domain rules, security, and quality. Read it at the start of every task. Inspect the repository and relevant tests before editing. Do not introduce microservices or Tailwind CSS.

## Backend code conventions (mandatory, from code review)
Traditional Layered Architecture: packages `controller`, `service`, `repository`, `model`, `dto`, `mapper`, `exception`, `config`, `constants`. Inside the layer packages, classes are grouped in domain sub-packages (`repository/product/`, `service/promotion/`, shared types in `<layer>/common/`); `config`, `constants`, `validation` stay flat. Never top-level feature packages and never a modular monolith. Lombok for boilerplate (`@RequiredArgsConstructor`, `@Slf4j`). MapStruct for all mapping. Models and DTOs are fields only, with no static factories and no nested types. No comments in code. Tunables live in YAML; literals go in a constants class. Use `Optional` against nulls. Custom repositories are annotated `@Repository`. Full list: "Mandatory code conventions" in `~/.claude/agents/backend.md` and PROJECT.md §4.

## Automatic Jira workflow — mandatory
Whenever the user message contains a Jira issue URL or issue key (for example `SCRUM-5`), treat it as a request to work on that issue. The user does not need to say "implement" or repeat workflow instructions.

1. Automatically load `.claude/skills/jira-feature-implementation/SKILL.md` and follow it.
2. Retrieve the issue through the connected Jira/Atlassian integration. Never pretend to have read an issue if access fails.
3. Do not begin coding before the analysis and approval gate in the skill.
4. If Jira access is unavailable, explain the missing connection/permission and ask for the smallest necessary action.
5. If multiple issues are supplied and scope is unclear, ask which issue to implement.

## Agent execution
Use actual available Claude Code agents/subagents. Required roles: Product Owner, Software Architect, relevant FE/BE Developer(s), QA Engineer. Involve Security for auth, personal data, payments, secrets, or uploads; DevOps for infrastructure, deployment, CI/CD, or monitoring.

Discover actual agent definitions and enabled plugins. A role name in this file does not install or launch an agent. If an agent is unavailable, disclose that and do not pretend it ran.

## Coding and security
- Follow `PROJECT.md`; do not silently change the stack or architecture.
- Implement only the approved Jira scope.
- Do not invent unresolved business rules.
- Backend is authoritative for business rules, prices, permissions, and inventory.
- Use environment variables. MongoDB Atlas must use `MONGODB_URI`.
- Never hardcode or commit `.env`, database credentials, JWT/payment secrets, or private keys.
- Add/update tests and docs. Do not claim checks passed unless run.

## Final report
Report Jira key/title, delivered scope, architecture decisions, files changed, API/database changes, agents actually invoked, exact test/build/lint commands and results, and remaining limitations.

Do not update Jira status, comments, assignees, or fields unless explicitly authorized by the user.
