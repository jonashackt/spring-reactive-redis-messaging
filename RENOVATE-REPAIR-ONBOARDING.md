# Plan: Onboarding to renovate-repair

Status: branch `renovate-repair-onboarding`, PR pending. Created 2026-12-23.
Reference: https://github.com/jonashackt/renovate-repair (README + docs/onboarding.md).

## Facts (verified)

- Stack: Maven single module (`pom.xml`), Spring Boot 2.7.18, CI pins Java 11
  (`11.0.33+100000001`, distribution `adopt`, `actions/setup-java@v2`).
  No Node, no deployment folder, no polyglot.
- Build workflow: `.github/workflows/build.yml`, name `build`, job `build`,
  command `mvn package --batch-mode --no-transfer-progress`. No deploy/publish jobs.
- Tests need Docker: `CoffeeControllerTest` starts Redis via
  `DockerComposeContainer` (testcontainers 1.21.4, JUnit 4). The repair agent's
  sandbox has no Docker, so in test failures it can only fix compile errors or escalate.
- Renovate PRs before onboarding: #30 (java-jdk 25, red: old Lombok from Boot 2.7 BOM
  cannot run on JDK 25), #28 (setup-java v6, red: `adopt` removed in v6),
  #25 (testcontainers 2, red: testcontainers 2 drops JUnit 4), #18 (Spring Boot 4,
  red: `release version 1.8 not supported`), #17 (rest-assured 7, red: needs Java 17),
  #27 (checkout v7, green), #15/#16 (abandoned, superseded).
- `actions/setup-java@v2` has no `java-version-file` input (checked via raw
  action.yml) — the action bump to v6 in this PR is required.
- Bot ID of `renovate-repair[bot]` is 367013718 (verified via
  `gh api 'users/renovate-repair[bot]' --jq .id`).
- `migrations` left at default `never`: Spring Boot majors (#18) escalate instead of
  being migrated. Can be switched to `majors` later (pilot repo
  `microservice-api-spring-boot` runs `migrations: majors`).

## Owner decisions (2026-12-23, onboarding doc step 2, new in commit e2d81847)

1. **Majors automerge: NO.** `renovate.json` keeps `"major": { "automerge": false }`
   — majors are reviewed and merged by a human. The repo's tests are thin (one
   Docker-based integration test, one ignored test), so a green build is not a
   trustworthy gate for a major.
2. **Migrations: NO (`never`).** Written explicitly into the thin workflow's
   `with:` block (required by the new doc). Spring Boot 4 majors escalate.
   Can be switched to `majors` later, only together with decision 1 answered
   deliberately (a migration written by the agent would then merge unreviewed).

## Done on this branch

- `.java-version` created with `11` (major of the pinned `11.0.33+100000001`).
- `build.yml`: `setup-java@v2` -> `@v6`, `adopt` -> `temurin`,
  `java-version` -> `java-version-file: .java-version`.
- `renovate.json`: `config:recommended`, `automergeType: "pr"`,
  `rebaseWhen: "conflicted"`, `gitIgnoredAuthors` for the bot, `major.automerge:
  false`, packageRule disabling `.github/workflows/*.lock.yml`.
- `.github/workflows/renovate-repair.md` (thin workflow) + compiled
  `renovate-repair.lock.yml`, `.gitattributes`, `.github/aw/actions-lock.json`,
  `.github/aw/imports/jonashackt/renovate-repair/5410d2e.../` (commit
  `5410d2e5041d9e176e93a1d644fbe89499471f06` = v1 tag).
- `.gitignore`: added `**/.github/aw/logs/`.
- README: renovate-repair badge (branch `master` in the URL).

## Open points

- [ ] User merges the PR (after the PR's own CI run proves `.java-version` resolves).
- [ ] After merge: verify on a red Renovate PR (#30 or #17) that the agent wakes up,
      fix or escalation appears (see onboarding step 6). Do not trigger runs manually
      without telling the user.
- [ ] Close obsolete PRs #28 (superseded by the setup-java@v6 bump) and #30
      (JDK patch bumps stop with `.java-version`, no Renovate manager for it).
- [ ] Renovate has no manager for `.java-version`: Java version changes only via the
      agent or a human. JDK patch bumps (former PRs #30/#31) stop.
- [ ] If a later step in CI installs a tool, mirror it in `pre-agent-steps:` of the
      thin workflow (nothing checks this).
- [ ] Consider `migrations: majors` later if Spring Boot major migrations should be
      attempted by the agent.

## Re-check commands

```bash
gh pr checks <pr>                                  # PR status
gh pr list --author "app/renovate"                 # open Renovate PRs
gh run list --branch master --limit 5              # master builds
gh aw compile --approve                            # recompile (needs gh extension github/gh-aw)
gh aw audit <run-id> -o /tmp/audit                 # inspect an agent run
```