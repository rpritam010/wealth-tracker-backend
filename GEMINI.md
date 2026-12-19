# Project Context: wealth-tracker-backend

## Architecture & Tech Stack
- **Build & Root:** Maven project inside `wealthManagement/` (`cd wealthManagement && ./mvnw test`)
- **Backend:** Java, Spring Boot (`WealthManagementApplication`)
- **Data Access:** MyBatis (`*Mapper.java` + XML mappers in `wealthManagement/src/main/resources/`)
- **Layered Flow:** `Controller` -> `Orchestrator` (`OrchestratorFactory` / `BaseOrchestrator`) -> `ServiceImpl` -> `Mapper`

## Mandatory Spec-Driven Chat Rules
For ANY feature development, bug fix, or enhancement requested in chat:
1. **Never edit source code directly first.** Always start by creating an OpenSpec change via `/openspec-propose` (or MCP `openspec_new_change`).
2. **Generate all spec artifacts** (`proposal.md`, `specs/`, `design.md`, and `tasks.md`) under `openspec/changes/` and wait for user review.
3. **Implement only after approval** using `/openspec-apply-change`, running Maven tests (`cd wealthManagement && ./mvnw test`) afterward.
4. **Archive completed work** with `/openspec-archive-change` so `openspec/specs/` stays updated.

## Free-Tier API Hygiene
- Read only targeted files needed for the active change rather than scanning the entire repository to stay within Google AI Studio's free RPM limits.

## Repository Markdown Documentation
@./wealthManagement/HELP.md
@./README.md
