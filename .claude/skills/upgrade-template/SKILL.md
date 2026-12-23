---
name: upgrade-template
description: Upgrade the Hoist Application Template itself (xh/app-template) to the latest Hoist releases, current dependencies and current XH standards, then verify it. Use this whenever someone working in the template repo asks to update, upgrade, refresh or modernize it, bump Hoist or any dependency, or check if it is out of date, even if they only say "I want to update this". Prefer it here over /xh:hoist-upgrade, which it runs as one step. Not for apps created from the template.
---

# Upgrade the Template

For maintainers of `xh/app-template`. If `origin` is another repo, stop and point to `/xh:hoist-upgrade`. New apps never keep this skill, because `init-app` deletes it.

Run end to end. The request already approves the latest stable Hoist releases and a new branch. Stop only for a choice that changes what new apps get. Follow the user's rules on commits and pushes.

## 1. Prepare

Branch from a clean, current `main` with `--no-track`. Check open PRs for overlap. Run `.claude/skills/upgrade-template/scripts/verify.sh` to see what already fails.

## 2. Upgrade Hoist

Run `/xh:hoist-upgrade` to the latest stable release. It covers hoist-core, hoist-dev-utils, upgrade notes and codemods.

## 3. Update everything else

Update client packages, pnpm, server libraries, the Gradle wrapper, GitHub Actions and Docker tags. Use the newest **released** Toolbox commit as the reference, not its `develop` head, which tracks SNAPSHOTs.

Finish the client with `pnpm update` in `client-app/`, even when `pnpm outdated` is clean. It refreshes transitive packages, which `pnpm outdated` does not list. Then check that `pnpm update --lockfile-only` leaves `pnpm-lock.yaml` unchanged.

Some traps:

- **Hoist's version caps.** Check `MAX_VERSION` in `kit/highcharts/index.ts` and `kit/ag-grid/index.ts` of the installed `@xh/hoist` before a major bump. Past the cap, Hoist disables charts or grids at runtime, and type checks and builds still pass.
- **Paired versions.** Keep these equal: `core-js` in `package.json` and the `pnpm-workspace.yaml` catalog, and Java in `gradle.properties`, `ci.yml` and the Tomcat image. The `check-changelog` action tag follows hoist-dev-utils.
- **Gradle locks.** Regenerate after any server change: `XH_CHECKOUTS=off ./gradlew dependencies --write-locks`.
- **Old workarounds.** Each override, pin and peer rule has a comment with its reason. Remove each one, reinstall and build. Restore only those still needed.

## 4. Compare with current standards

- **AI tooling:** compare `.mcp.json`, `.claude/settings.json` and `CLAUDE.md` with what `xh:onboard-app` and its templates produce now.
- **Toolbox:** diff the build, config, CI, Docker and auth files both repos share. Take general fixes, not Toolbox features. The template has no OAuth provider on purpose.
- **Docs:** fix old names, commands and versions in `README.md` and `CLAUDE.md`.

## 5. Verify

Run `verify.sh` again. It also builds and boots a new app made by `init-app`.

Then run `xh-server start --agent-login` and check the app in a browser: the Work tab, and About, Roles and Objects in the Admin Console. Only the AG Grid license notice should show as a console error. If another Hoist app is running, use `http://hoistapp.localhost:<port>`, because apps on `localhost` overwrite each other's session cookies.

## 6. Report

List version changes, packages held back and why, workarounds removed, and any bugs found in Hoist libraries.
