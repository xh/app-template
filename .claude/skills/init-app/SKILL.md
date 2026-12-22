---
name: init-app
description: Turn a fresh copy of the Hoist Application Template into a new app. Sets the app code, name and package everywhere, removes template-only files, then verifies that the app builds and runs. Use as the first step after creating a repo from this template, or when the user asks to set up, initialize, rename or rebrand a new Hoist app here.
---

# Set Up a New App

Run this once, in a new repo created from the template. It deletes itself at the end.

## 1. Check the repo

- If `origin` is `xh/app-template`, stop. This is the template, not a new app. If the user cloned the template to start an app, ask them for the new remote, or offer to remove `origin`.
- The tree must be clean and have at least one commit.

## 2. Get three values

Use what the user already gave you. Ask once for the rest, and suggest a value for each.

| Value | Rule | Example |
|---|---|---|
| App code | Lowercase letters and digits. It names the env vars, the default DB schema and the log folder, so it is hard to change later. | `acmetrader` |
| App name | Shown to users | `Acme Trader` |
| Package | Root package for server classes | `com.acme.trader` |

## 3. Run the script

```bash
node .claude/skills/init-app/scripts/init-app.mjs --code acmetrader --name "Acme Trader" --package com.acme.trader
```

It renames the app in every config file, doc and env var, moves the server packages, removes the template-only sections of `README.md` and `CLAUDE.md`, and deletes this skill and `upgrade-template`. It commits nothing.

## 4. Verify

You have already read these steps, so carry on after the script deletes this file.

1. `git grep --untracked -nE "hoistapp|HOISTAPP|io[./]xh[./]app"` finds nothing.
2. If there is no `.env`, copy `.env.template` to `.env`.
3. From `client-app/`: `pnpm install`, `pnpm lint`, `pnpm typecheck`, `pnpm test`.
4. From the root: `./gradlew build`.
5. `xh-server start --agent-login`, then `xh-server wait`. Log in with the user and password in `xh-server.json` and load `/app` and `/admin`. If another Hoist app runs on `localhost`, use `http://<code>.localhost:<port>`, so the two do not share session cookies. Stop the servers when done.

## 5. Hand over

Show a short summary of the changes, then go through the decisions the script cannot make. Do not make them unasked.

- **Database**: replace in-memory H2. See `DBConfig.groovy`, `build.gradle` and `.env.template`.
- **Auth**: the app starts with a local password login. Before production, add an OAuth provider in `AuthModel.ts` and `AuthenticationService.groovy`. Toolbox has working examples for Auth0 and Entra ID.
- **Cluster networking**: `ClusterConfig.groovy` holds settings for XH's own AWS network. Change them before the first deployment.
- **AG Grid license**: goes in the `jsLicenses` config.
- **Icons**: replace the favicons in `client-app/public/`.
- **`LICENSE`**: the template's Apache license. Replace or delete it for a private app.
- **CI**: add the `FONTAWESOME_PACKAGE_TOKEN` secret to the repo.

Follow the user's rules on commits. If they want one, `Set up <App Name> from the Hoist template` is a good first message. Tell the user to restart Claude Code, so it picks up the installed Hoist Docs server.
