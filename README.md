# Hoist Application Template

<!-- template:start -->
This repository is a minimal starting point for a new Hoist application. It includes the boilerplate
for the Grails server and TypeScript client, on recent releases of
[Hoist Core](https://github.com/xh/hoist-core) and [Hoist React](https://github.com/xh/hoist-react).

## Start a New App

1. On GitHub, choose **Use this template** to create the new repo, then clone it.
2. Set the app's code, name and package. Either open the repo in Claude Code and ask it to set up
   the new app, which runs the `init-app` skill, or run the script yourself:

   ```
   node .claude/skills/init-app/scripts/init-app.mjs --code acmetrader --name "Acme Trader" --package com.acme.trader
   ```

   The script needs only Node. It renames the app everywhere, moves the server packages, and removes
   the template-only docs and skills, itself included.
3. Set up your machine and run the app, as described below.

To move the template itself to new Hoist releases, use the `upgrade-template` skill.

<!-- template:end -->
This is a [Hoist](https://github.com/xh/hoist-react) application, with a Grails server built on
Hoist Core and a TypeScript client built on Hoist React.

## Important Caveats

This app runs "out of the box" after cloning, and so includes a few default configurations that are
*not* suitable for running in production, specifically:

* An in-memory database (H2) is specified. This will allow the app to start, but no changes will be
  persisted. You will quickly wish to connect to a real database, even for local exploration.
    * You will need to add an appropriate JDBC driver (and should remove the H2 dependency) to
      `build.gradle` and update your `.env` with required connection details.
    * After any change to server dependencies, update the Gradle lockfiles with
      `XH_CHECKOUTS=off ./gradlew dependencies --write-locks` and commit them.
    * The included `DBConfig.groovy` includes some MySQL-based configuration - contact XH for help
      modifying this appropriately for use with another database.

* The only login is a local admin user with a password, created at startup. The server accepts
  passwords only when `APP_HOISTAPP_USE_PASSWORD_LOGIN=true`, which `.env.template` sets for local
  development. Do not set it in production.
    * Before production, add your OAuth provider or another authentication scheme in `AuthModel.ts`
      and `AuthenticationService.groovy`. Then remove the bootstrap routine and support for user
      passwords.
    * Hoist has clients for Auth0 and Microsoft Entra ID in `@xh/hoist/security`. Your server must
      validate the tokens they provide. [Toolbox](https://github.com/xh/toolbox) has working
      examples for both providers.

* AG Grid (https://www.ag-grid.com/) ships with both its Community and Enterprise modules
  registered in `Bootstrap.ts`. Enterprise is **not optional for a standard Hoist app** - the
  Admin Console's Cluster Objects, Activity Tracking, and Roles tabs are tree grids, and tree data
  is an Enterprise-only module.

  Enterprise requires a paid license. Until you add one, grids remain fully functional but render
  an evaluation watermark and log a console error. Add your key via the bootstrapped `jsLicenses`
  app config under `agGrid` (Admin Console > Configs), or hard-code it in `Bootstrap.ts` if you
  are working in a private repo.

## Development Environment Setup

The local prerequisites are:

* **Java JDK 25** - with `java` on your system PATH or `JAVA_HOME` set to the JDK install location.
    * Many IDEs offer a built-in way to manage JDKs and run projects under a particular JDK. If you
      are using IntelliJ, you can set the JDK in the project settings (File > Project Structure)
      and then run the app from the IDE. In that case, we recommend the JetBrains (JBR) distro.
    * Windows users can also install an [OpenJDK distro from Microsoft](https://learn.microsoft.com/en-us/java/openjdk/download),
      as just one option, or download and unpack a zipped JDK without an install routine and add it
      to your `PATH` or set `JAVA_HOME` (no admin rights required).
    * Mac users can use [Homebrew](https://brew.sh/) to install with `brew install openjdk@25`, or
      use SDKMan (https://sdkman.io/) for a more general-purpose JDK manager.
    * Validate by running `java -version` in a terminal.
* **Node 22.18 or newer + pnpm**
    * Install Node from [nodejs.org](https://nodejs.org/en/download/) or via a package manager.
      `client-app/.nvmrc` tracks `lts/*`, so `nvm use` picks a suitable version.
    * pnpm is the package manager, pinned via the `packageManager` field in
      `client-app/package.json`. Enable Corepack once with `corepack enable pnpm` and it will
      install the pinned version on first use.
    * Validate by running `node -v` and `pnpm -v` in a terminal.
* **A Font Awesome Pro token** - hoist-react depends on the `@fortawesome/*` Pro packages.
  `client-app/.npmrc` points at the Pro registry but deliberately carries no credential. Add
  `//npm.fontawesome.com/:_authToken=<your-token>` to your `~/.npmrc` before installing.

## Running the App

Once you have installed the above and cloned the repo, `cd` into the project directory and run:

```
cp .env.template .env
```

This will copy the default/template environment variable file into a working .env file, where the
values within will be read by the Gradle build and made available to the app as environment
variables. (The variables used follow a naming convention that exposes them as "instance configs",
readable via `getInstanceConfig('someKey')`.)

To start the Grails server, run:

```
./gradlew bootRun
```

This will download a portable version of Gradle, the server-side build tool, download all required
server-side dependencies, and start the server. Look for a line like:

```
Grails application running at http://localhost:8080 in environment: development
```

to confirm that the server has started, then leave running in that terminal and start another shell.
From there, run:

```
cd client-app
pnpm install
pnpm start
```

to install the client-side dependencies and start the client application via the Rsbuild dev server.
Your browser should open automatically to `http://localhost:3000/app` and display a login screen.

As mentioned above, a default local user with password is created by the Bootstrap routine, so you
can login as `admin@xh.io / admin` and explore the (very minimal) app. Visit
`http://localhost:3000/admin` to check out the built-in Admin Console.

You can also run both servers in the background with `xh-server start`. It comes with the client
dependencies, at `client-app/node_modules/.bin/xh-server`, or install it once for all Hoist apps with
`npm install -g @xh/hoist-cli`. Many developers use IDE run configurations instead.

## Tests

* **Client**: run `pnpm test` from `client-app`. The sample spec,
  `client-app/src/app/work/WorkModel.spec.ts`, uses Hoist's test kit, which runs Hoist's client
  services against a fake server.
* **Server**: run `./gradlew test`. The Spock specs in `src/test/groovy` use `hoist-core-test`.
  `ControllerSecuritySpec` fails if a controller action has no access annotation.

## AI Coding Agents

The repo is set up for Claude Code, and `CLAUDE.md` works for other agents.

* **Hoist Docs** (`.mcp.json`) serves the documentation and API reference for the exact Hoist
  versions this app uses. It needs `pnpm install` first. Restart Claude Code after the first install
  and after each Hoist upgrade.
* **The `xh` plugin** has skills for Hoist development and upgrades. Install it once per machine:
  `claude plugin install xh@hoist-ai --scope user`. To upgrade Hoist, run `/xh:hoist-upgrade`.

## Next Steps

* Review the important caveats above, as they cover several immediate items you will want to review
  and adjust around the database, auth, and licensed dependencies.
* `ClusterConfig.groovy` holds Hazelcast network settings for XH's own AWS environment. Change them
  before your first deployment.
* `CHANGELOG.md` holds the release notes that the app shows to its users. Add entries as fragments
  in `changelog.d/`, not in `CHANGELOG.md` itself. See [`changelog.d/README.md`](changelog.d/README.md).
* The CI workflow (`.github/workflows/ci.yml`) lints, type-checks, tests, and builds the client, and
  builds and tests the server, on each PR and push to `main`. Add your Font Awesome Pro token to the
  repo's Actions secrets as `FONTAWESOME_PACKAGE_TOKEN` so it can install the client.

After that is complete, all that remains is for you to write the rest of the application. Easy! ✨

------------------------------------------
info@xh.io | https://xh.io
