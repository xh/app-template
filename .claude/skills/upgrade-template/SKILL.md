---
name: upgrade-template
description: Maintain the Hoist Application Template itself (xh/app-template). Moves it to the latest Hoist releases, brings every other dependency and the AI tooling up to XH's current standard, and verifies the template and a new app made from it. Use when asked to update, upgrade or refresh this template. Not for apps created from it, which use /xh:hoist-upgrade.
---

# Upgrade the Template

Brings the template to the state a new app should start from today. New apps never keep this skill: `init-app` deletes it.

Run it end to end without stopping for approval. A request to upgrade the template approves the newest stable Hoist releases as the target, and a new branch. Stop only for a judgment call that changes what new apps get. Follow the user's rules on commits, and never push.

## 1. Prepare

1. Confirm `git remote get-url origin` is `xh/app-template`. If not, stop and point to `/xh:hoist-upgrade`.
2. Start from a clean, current `main`. Create `upgrade/hoist-v<from>-to-v<to>` with `--no-track`.
3. Check open PRs with `gh pr list`. Fold in or note any that overlap.
4. Run `.claude/skills/upgrade-template/verify.sh`, so you know what already fails.

## 2. Upgrade Hoist

Run `/xh:hoist-upgrade` to the latest stable release. It covers hoist-core, hoist-dev-utils, upgrade notes and codemods. Its plan is already approved. Take the newest patch of each library.

## 3. Bring other dependencies to standard

The reference is the newest **released** Toolbox: the commit in `xh/toolbox` named `Toolbox <version> - release against Hoist ...`. Its `develop` head tracks SNAPSHOTs, so do not copy from there. hoist-react's own `devDependencies` show newer versions that Hoist is already tested with.

Hoist sets hard limits that `pnpm outdated` does not show. Check these before any major bump:

- `MIN_VERSION` and `MAX_VERSION` in `kit/highcharts/index.ts` and `kit/ag-grid/index.ts` of `client-app/node_modules/@xh/hoist`. Outside that range, charts or grids are disabled at runtime with only a console error. Type checks and builds still pass.
- `peerDependencies` in Hoist's `package.json`.

Then update:

| What | Where | Latest from |
|---|---|---|
| Client packages | `client-app/package.json` | `pnpm outdated` |
| `core-js` | `package.json` and the `catalog` in `pnpm-workspace.yaml`, kept equal | npm |
| pnpm | `packageManager`, with its sha512 hash in hex | `npm view pnpm dist.integrity` |
| Server libraries | `build.gradle` | Maven Central |
| Gradle | `./gradlew wrapper --gradle-version <v>`, twice. Restore `gradlew.bat` if only its line endings changed. | Gradle releases |
| Gradle locks | `XH_CHECKOUTS=off ./gradlew dependencies --write-locks` | |
| GitHub Actions | `.github/workflows/`. Pin `check-changelog` to the hoist-dev-utils release in use. | `gh release view -R <repo>` |
| Java | `majorJavaVersion`, the Tomcat image tag and `ci.yml`, kept equal | Toolbox |

Run `pnpm dedupe` last. Report each package held below its latest version, with the reason.

## 4. Remove what is no longer needed

Each override, pin, peer rule and declined build script is a workaround with a comment that gives its reason. Test each one: remove it, reinstall, and run `pnpm peers check` and the build. Delete those that nothing needs.

## 5. Compare with current standards

1. **AI tooling.** Compare `.mcp.json`, `.claude/settings.json` and `CLAUDE.md` with what the `xh:onboard-app` skill and its `templates/` produce now. Update the primer text, and list every skill the plugin ships under `permissions.allow`.
2. **Toolbox.** Diff the files both repos share: Gradle files, `settings.gradle`, `xh-server.json`, `rsbuild.config.mjs`, `vitest.config.mts`, `tsconfig.json`, `.gitignore`, workflows, Docker files, `BootStrap`, `DBConfig`, and the auth services and `AuthModel`. Take general fixes. Leave Toolbox's own features.
3. **Docs.** Search `README.md` and `CLAUDE.md` for old names, commands and version numbers. Text only for the template goes between `<!-- template:start -->` and `<!-- template:end -->`.

## 6. Verify

1. Run `verify.sh` again. All steps must pass. It includes a new app made by `init-app`, so a new file that names the app or its package is covered.
2. Start the app with `xh-server start --agent-login` and open it in a browser. Check the Work tab grid, and in the Admin Console the About tab versions, Objects and Roles. The last two need AG Grid Enterprise. The console must show no errors except the AG Grid license notice.

If another Hoist app runs on `localhost`, use `http://hoistapp.localhost:<port>` instead. Browsers share cookies across ports, so the apps replace each other's sessions.

## 7. Report

List versions from and to, packages held back and why, code changes, workarounds removed, and results. Name anything that looks like a bug in a Hoist library, so it gets fixed there.
