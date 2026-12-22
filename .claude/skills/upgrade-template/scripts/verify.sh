#!/usr/bin/env bash
# Verifies the template, then a new app made from it with init-app. Run from anywhere in the repo.
# Uses the working tree, so it covers uncommitted changes. Writes logs to a temporary folder.
set -uo pipefail

# Test the released libraries, not any local checkouts.
export XH_CHECKOUTS=off

root="$(git rev-parse --show-toplevel)"
tmp="$(mktemp -d)"
app="$tmp/new-app"
failed=0
server=""

cleanup() {
    [ -n "$server" ] && "$server" stop --dir "$app" >/dev/null 2>&1
    return 0
}
trap cleanup EXIT

step() {
    local name="$1" log="$tmp/$(echo "$1" | tr ' /' '--').log"
    shift
    if "$@" >"$log" 2>&1; then
        echo "ok    $name"
    else
        echo "FAIL  $name - $log"
        failed=1
    fi
}

pnpm_in() { (cd "$1/client-app" && shift && pnpm "$@"); }
gradle_in() { (cd "$1" && shift && ./gradlew "$@"); }

checks() {
    local label="$1" dir="$2"
    step "$label install" pnpm_in "$dir" install --frozen-lockfile
    step "$label lint" pnpm_in "$dir" lint
    step "$label typecheck" pnpm_in "$dir" typecheck
    step "$label unit tests" pnpm_in "$dir" test
    step "$label client build" pnpm_in "$dir" build
    step "$label changelog" pnpm_in "$dir" changelog check
    step "$label server build" gradle_in "$dir" clean build
}

# Asks the Hoist Docs server, as an agent would, which libraries it serves.
hoist_docs() {
    local out
    out="$(cd "$1" && printf '%s\n%s\n' \
        '{"jsonrpc":"2.0","id":1,"method":"initialize","params":{"protocolVersion":"2025-06-18","capabilities":{},"clientInfo":{"name":"verify","version":"1"}}}' \
        '{"jsonrpc":"2.0","id":2,"method":"tools/call","params":{"name":"hoist-ping","arguments":{}}}' |
        node client-app/node_modules/@xh/hoist-docs/bin/hoist-docs.mjs)"
    echo "$out"
    grep -q "@xh/hoist $(node -p "require('$1/client-app/node_modules/@xh/hoist/package.json').version")" <<<"$out" &&
        grep -q "hoist-core $(sed -n 's/^hoistCoreVersion=//p' "$1/gradle.properties")" <<<"$out"
}

make_app() {
    mkdir "$app" && cd "$root" || return 1
    git ls-files -co --exclude-standard -z | while IFS= read -r -d '' f; do
        [ -e "$f" ] && mkdir -p "$app/$(dirname "$f")" && cp -p "$f" "$app/$f"
    done
    cd "$app" && git init -q && git add -A &&
        git -c user.name=verify -c user.email=verify@localhost commit -qnm "Template" &&
        node .claude/skills/init-app/scripts/init-app.mjs \
            --code smoketest --name "Smoke's Test" --package com.acme.smoke &&
        cp .env.template .env
}

no_leftovers() {
    cd "$app" || return 1
    ! grep -rnIE "hoistapp|HOISTAPP|'Hoist App'|io[./]xh[./]app|template:(start|end)|init-app|upgrade-template" . \
        --exclude-dir=.git --exclude-dir=node_modules
}

boot() {
    local base jar="$tmp/cookies"
    server="$app/client-app/node_modules/.bin/xh-server"
    "$server" start grails --agent-login --dir "$app" && "$server" wait grails --dir "$app" || return 1
    base="$("$server" status --dir "$app" | sed -nE 's/.*grails .*running.* on ([0-9]+).*/http:\/\/localhost:\1/p')"
    curl -sf -c "$jar" "$base/xh/login" -d username=agent@xh.io -d password=localDevOnly |
        grep '"success":true' && curl -sf -b "$jar" "$base/helloWorld" | grep greeting
}

checks "template" "$root"
step "template hoist docs" hoist_docs "$root"
step "new app init" make_app
step "new app leftovers" no_leftovers
checks "new app" "$app"
step "new app hoist docs" hoist_docs "$app"
step "new app boot and login" boot

if [ "$failed" = 0 ]; then
    cleanup
    server=""
    rm -rf "$tmp"
    echo "All checks passed."
else
    echo "Logs and the new app are in $tmp"
fi
exit "$failed"
