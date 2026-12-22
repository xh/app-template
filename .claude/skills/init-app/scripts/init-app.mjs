#!/usr/bin/env node
/**
 * Turns a fresh copy of the Hoist Application Template into a new app: sets its code, name and
 * package, then deletes the parts that only the template needs, this script included.
 *
 *   node .claude/skills/init-app/scripts/init-app.mjs --code acmetrader --name "Acme Trader" \
 *       --package com.acme.trader
 *
 * Needs Node only, so it runs before any install. Works on a clean git tree and commits nothing,
 * so `git diff` shows every change.
 */
import {execFileSync} from 'node:child_process';
import fs from 'node:fs';
import path from 'node:path';
import {parseArgs} from 'node:util';

const TEMPLATE = {code: 'hoistapp', name: 'Hoist App', pkg: 'io.xh.app'};
const SOURCE_ROOTS = [
    'grails-app/controllers',
    'grails-app/domain',
    'grails-app/init',
    'grails-app/services',
    'src/main/groovy',
    'src/test/groovy'
];
const NAME_FILES = [
    'gradle.properties',
    'client-app/rsbuild.config.mjs',
    'client-app/vitest.config.mts',
    'client-app/src/apps/app.ts'
];
const TEMPLATE_ONLY = ['.claude/skills/init-app', '.claude/skills/upgrade-template'];
const SKIP = /(^|\/)(pnpm-lock\.yaml|.*\.lockfile|gradlew(\.bat)?|LICENSE)$|\.(png|jar|svg)$/;

function fail(msg) {
    console.error(`init-app: ${msg}`);
    process.exit(1);
}

function git(...args) {
    return execFileSync('git', args, {encoding: 'utf8', stdio: ['ignore', 'pipe', 'ignore']}).trim();
}

function readOptions() {
    const option = {type: 'string'};
    let values;
    try {
        ({values} = parseArgs({options: {code: option, name: option, package: option}}));
    } catch (e) {
        fail(e.message);
    }
    const {code, name, package: pkg} = values;
    if (!code || !name || !pkg) fail('--code, --name and --package are all required.');
    if (!/^[a-z][a-z0-9]*$/.test(code)) {
        fail('--code must be lowercase letters and digits, starting with a letter.');
    }
    if (!/^[\x20-\x7e]+$/.test(name) || name.includes('\\')) {
        fail('--name must be plain ASCII with no backslash.');
    }
    if (!/^[a-z][a-z0-9_]*(\.[a-z][a-z0-9_]*)+$/.test(pkg)) {
        fail('--package must be a dotted lowercase package, such as com.acme.trader.');
    }
    return {code, name, pkg};
}

function checkRepo() {
    let root;
    try {
        root = git('rev-parse', '--show-toplevel');
        git('rev-parse', 'HEAD');
    } catch {
        fail('not a git repo with a commit. Run `git init`, then commit the template files first.');
    }
    process.chdir(root);

    let origin = '';
    try {
        origin = git('remote', 'get-url', 'origin');
    } catch {
        // No remote is fine.
    }
    if (/[/:]xh\/app-template(\.git)?$/.test(origin)) {
        fail('origin is the template itself. Point origin at the new app, or remove it, first.');
    }
    if (git('status', '--porcelain')) fail('the working tree has changes. Commit or stash them first.');
    const props = fs.readFileSync('gradle.properties', 'utf8').split(/\r?\n/);
    if (!props.includes(`xhAppCode=${TEMPLATE.code}`)) {
        fail('gradle.properties does not have the template app code. Has this app been set up already?');
    }
}

function rewriteFiles({code, name, pkg}) {
    const files = git('ls-files').split('\n').filter(f => !SKIP.test(f));
    // Git ignores .env, but a developer may have copied it already.
    if (fs.existsSync('.env')) files.push('.env');

    for (const file of files) {
        const before = fs.readFileSync(file, 'utf8');
        let text = before;
        if (file.endsWith('.md')) {
            text = text
                .replace(/<!-- template:start -->[\s\S]*?<!-- template:end -->\n*/g, '')
                .replace(/^# Hoist Application Template$/m, () => `# ${name}`);
        }
        if (NAME_FILES.includes(file)) {
            const value = /\.m?ts$|\.mjs$/.test(file) ? name.replaceAll("'", "\\'") : name;
            text = text.replace(/Hoist App\b/g, () => value);
        }
        text = text
            .replaceAll(TEMPLATE.code, code)
            .replaceAll(TEMPLATE.code.toUpperCase(), code.toUpperCase())
            .replace(/\bio\.xh\.app\b/g, pkg)
            .replace(/\bio\/xh\/app\b/g, pkg.replaceAll('.', '/'));
        if (text !== before) fs.writeFileSync(file, text);
    }
}

function movePackages({pkg}) {
    if (pkg === TEMPLATE.pkg) return;
    for (const root of SOURCE_ROOTS) {
        const from = path.join(root, ...TEMPLATE.pkg.split('.')),
            to = path.join(root, ...pkg.split('.')),
            // The new package may nest inside the old one, so move by way of a temporary folder.
            tmp = path.join(root, '.init-app-tmp');
        if (!fs.existsSync(from)) continue;
        fs.renameSync(from, tmp);
        for (let dir = path.dirname(from); dir !== root; dir = path.dirname(dir)) {
            if (fs.readdirSync(dir).length) break;
            fs.rmdirSync(dir);
        }
        fs.mkdirSync(path.dirname(to), {recursive: true});
        fs.renameSync(tmp, to);
    }
}

const options = readOptions();
checkRepo();
rewriteFiles(options);
movePackages(options);
TEMPLATE_ONLY.forEach(dir => fs.rmSync(dir, {recursive: true, force: true}));

console.log(
    `Set up ${options.name} (${options.code}, ${options.pkg}).\n` +
        'Removed the template-only skills. Review with `git status` and `git diff`.'
);
