#!/usr/bin/env node
/**
 * config-contract-check.js — E-6 配置契约静态门禁
 *
 * 规则：
 *   R1 未登记变量：yml / compose / .env.example / Dockerfile / logback / CI 中出现的
 *      大写环境变量必须在 config/env-contract.json 登记（允许别名）。
 *   R2 默认值漂移：同一变量在不同来源的默认值必须与契约一致；
 *       profile 差异用 profileDefaults / composeDefault / exampleDefault 显式声明。
 *   R3 生产密钥：secret + prodMustOverride 的变量不得在生产配置里带非空默认值，
 *      且 docker-compose.prod.yml 必须用 ${VAR:?} 强制注入。
 *   R4 死配置：契约变量必须至少被一个来源消费（CI/部署专用变量除外）。
 *   R5 端口与暴露面：生产 actuator 管理端口不得等于业务 8080，暴露面不得为 *。
 *   R6 profile 完整性：spring.profiles.group 中每个 profile 必须有 application-<p>.yml；
 *      数据库名必须小写。
 *   R7 CI 变量：CI env 中出现的变量必须在契约内。
 *   R8 示例覆盖：非 CI 专用变量必须在 .env.example 出现（E-6 收口：示例是唯一人工入口，
 *      示例漏登记等于该变量在部署文档里不存在）。
 *
 * 用法：
 *   node bin/config-contract-check.js
 *   node bin/config-contract-check.js --self-test
 */

'use strict';

const fs = require('fs');
const path = require('path');

const ROOT = path.resolve(__dirname, '..');

const SOURCES = [
  { file: 'yu-admin/src/main/resources/application.yml', kind: 'yaml', profile: 'base' },
  { file: 'yu-admin/src/main/resources/application-dev.yml', kind: 'yaml', profile: 'dev' },
  { file: 'yu-admin/src/main/resources/application-test.yml', kind: 'yaml', profile: 'test' },
  { file: 'yu-admin/src/main/resources/application-prod.yml', kind: 'yaml', profile: 'prod' },
  { file: 'yu-admin/src/main/resources/application-druid.yml', kind: 'yaml', profile: 'base' },
  { file: 'yu-admin/src/test/resources/application-it.yml', kind: 'yaml', profile: 'it' },
  { file: 'yu-admin/src/main/resources/logback.xml', kind: 'yaml', profile: 'base' },
  { file: 'docker-compose.yml', kind: 'compose', profile: 'base' },
  { file: 'docker-compose.prod.yml', kind: 'compose', profile: 'prod' },
  { file: '.env.example', kind: 'env', profile: 'example' },
  { file: 'Dockerfile', kind: 'dockerfile', profile: 'deploy' },
  { file: '.github/workflows/ci.yml', kind: 'ci', profile: 'ci' }
];

const PROFILE_FILES = ['dev', 'prod', 'test'];
const SERVER_PORT = '8080';

function readText(root, rel) {
  try {
    return fs.readFileSync(path.join(root, rel), 'utf8').replace(/^\uFEFF/, '');
  } catch {
    return null;
  }
}

function stripQuotes(value) {
  return String(value == null ? '' : value).trim().replace(/^"(.*)"$/, '$1').replace(/^'(.*)'$/, '$1');
}

/**
 * 解析 yml / compose / xml / logback 中的 ${VAR} 与 ${VAR:default}。
 * 嵌套占位符（如 ${A:${b:}}）只登记变量名，不比较默认值。
 */
function collectPlaceholders(text, kind) {
  const out = [];
  if (!text) return out;

  if (kind === 'env') {
    for (const line of text.split(/\r?\n/)) {
      if (/^\s*#/.test(line)) continue;
      const m = line.match(/^([A-Z][A-Z0-9_]*)=(.*)$/);
      if (m) out.push({ name: m[1], value: stripQuotes(m[2]) });
    }
    return out;
  }

  if (kind === 'dockerfile') {
    for (const line of text.split(/\r?\n/)) {
      if (/^\s*#/.test(line)) continue;
      const re = /\b([A-Z][A-Z0-9_]+)=("[^"]*"|[^\s\\]+)/g;
      let m;
      while ((m = re.exec(line))) {
        out.push({ name: m[1], value: stripQuotes(m[2]) });
      }
    }
    return out;
  }

  if (kind === 'ci') {
    const keys = new Set();
    let envIndent = null;
    for (const line of text.split(/\r?\n/)) {
      if (/^\s*env:\s*$/.test(line)) {
        envIndent = (line.match(/^\s*/) || [''])[0].length;
        continue;
      }
      if (envIndent === null) continue;
      if (line.trim() === '') continue;
      const indent = (line.match(/^\s*/) || [''])[0].length;
      if (indent <= envIndent) {
        envIndent = null;
        continue;
      }
      const m = line.match(/^\s+([A-Z][A-Z0-9_]*):/);
      if (m) keys.add(m[1]);
    }
    for (const m of text.matchAll(/\$\{\{\s*env\.([A-Z][A-Z0-9_]*)\s*\}\}/g)) keys.add(m[1]);
    return [...keys].map((name) => ({ name, value: undefined }));
  }

  // yaml / compose / xml
  const nameRe = /\$\{([A-Z][A-Z0-9_]+)/g;
  let m;
  while ((m = nameRe.exec(text))) {
    const start = m.index;
    const rest = text.slice(start);
    const full = rest.match(/^\$\{([A-Z][A-Z0-9_]+)(?::(-?)([^${}]*))?\}/);
    let value;
    if (full && full[3] !== undefined && !String(full[3]).startsWith('?')) {
      value = full[3];
    }
    out.push({ name: m[1], value });
    nameRe.lastIndex = start + m[0].length;
  }
  return out;
}

function expectedDefault(variable, kind, profile) {
  if (kind === 'env' && variable.exampleDefault !== undefined) return variable.exampleDefault;
  if (variable.profileDefaults && variable.profileDefaults[profile] !== undefined) {
    return variable.profileDefaults[profile];
  }
  if (kind === 'compose' && variable.composeDefault !== undefined) return variable.composeDefault;
  return variable.default;
}

function checkAll({ root, files, exists }) {
  const findings = [];
  const add = (code, file, message) => findings.push({ code, file, message });

  const contractText = files['config/env-contract.json'];
  let contract;
  try {
    contract = JSON.parse(contractText);
  } catch (e) {
    add('CONTRACT_INVALID', 'config/env-contract.json', `契约 JSON 解析失败：${e.message}`);
    return findings;
  }

  const vars = new Map();
  const duplicates = new Set();
  for (const v of contract.variables || []) {
    if (vars.has(v.name)) duplicates.add(v.name);
    vars.set(v.name, v);
  }
  for (const name of duplicates) {
    add('CONTRACT_DUPLICATE', 'config/env-contract.json', `变量重复登记：${name}`);
  }

  // 收集所有来源
  const occurrences = [];
  for (const src of SOURCES) {
    const text = files[src.file];
    if (text == null) {
      if (src.kind !== 'ci') add('SOURCE_MISSING', src.file, '配置来源文件不存在');
      continue;
    }
    for (const item of collectPlaceholders(text, src.kind)) {
      occurrences.push({ ...item, file: src.file, kind: src.kind, profile: src.profile });
    }
  }

  const used = new Map();
  for (const occ of occurrences) {
    used.set(occ.name, (used.get(occ.name) || 0) + 1);
    const v = vars.get(occ.name);
    if (!v) {
      add('UNREGISTERED', occ.file, `未在 config/env-contract.json 登记：${occ.name}`);
      continue;
    }
    if (v.strict !== false && occ.value !== undefined) {
      const expected = stripQuotes(expectedDefault(v, occ.kind, occ.profile));
      if (stripQuotes(occ.value) !== expected) {
        add(
          'DEFAULT_MISMATCH',
          occ.file,
          `${occ.name} 默认值不一致：期望 "${expected}"，实际 "${stripQuotes(occ.value)}"`
        );
      }
    }
    if (v.secret && v.prodMustOverride) {
      const prodText =
        (occ.profile === 'prod' ? files[occ.file] : '') || '';
      const literal = new RegExp(`^\\s*${occ.name}:\\s*([^\\s$#][^\\n]*)$`, 'm');
      const defaulted = new RegExp(`\\$\\{${occ.name}:([^?$][^}]*)\\}`);
      const lm = prodText.match(literal);
      const dm = prodText.match(defaulted);
      if ((lm && stripQuotes(lm[1]) !== '') || (dm && stripQuotes(dm[1]) !== '')) {
        add('SECRET_DEFAULT_IN_PROD', occ.file, `${occ.name} 在生产配置中不得带非空默认值`);
      }
    }
  }

  // R4 死配置（CI/部署专用变量允许只出现在非解析位置）
  for (const v of contract.variables || []) {
    const scopes = v.scope || [];
    if (scopes.includes('ci')) continue;
    if (!used.has(v.name)) add('DEAD_VAR', 'config/env-contract.json', `变量没有任何消费者：${v.name}`);
  }

  // R3 生产密钥必须用 :? 强制注入
  const prodCompose = files['docker-compose.prod.yml'] || '';
  for (const v of contract.variables || []) {
    if (!v.secret || !v.prodMustOverride) continue;
    if (!new RegExp(`\\$\\{${v.name}:\\?`).test(prodCompose)) {
      add('PROD_SECRET_NOT_REQUIRED', 'docker-compose.prod.yml', `生产必须用 \${${v.name}:?} 强制注入`);
    }
  }

  // R5 端口与暴露面
  const mgmt = vars.get('MANAGEMENT_SERVER_PORT');
  if (mgmt) {
    const prodPort = stripQuotes(expectedDefault(mgmt, 'compose', 'prod'));
    if (prodPort === SERVER_PORT) {
      add('MANAGEMENT_PORT_CONFLICT', 'config/env-contract.json', `生产管理端口不得等于业务端口 ${SERVER_PORT}`);
    }
  }
  const exposure = vars.get('MANAGEMENT_EXPOSURE_INCLUDE');
  if (exposure) {
    const prodExposure = stripQuotes(expectedDefault(exposure, 'yaml', 'prod'));
    if (prodExposure === '*') {
      add('ACTUATOR_EXPOSURE_WILDCARD', 'config/env-contract.json', '生产 actuator 暴露面不得为 *');
    }
  }

  // R6 profile 完整性
  for (const p of PROFILE_FILES) {
    const file = `yu-admin/src/main/resources/application-${p}.yml`;
    if (!exists(file)) add('PROFILE_FILE_MISSING', file, `spring.profiles.group 声明的 ${p} profile 缺少配置文件`);
  }
  const dbName = vars.get('DB_NAME');
  if (dbName && !/^[a-z0-9_-]+$/.test(stripQuotes(dbName.default))) {
    add('DB_NAME_NOT_LOWERCASE', 'config/env-contract.json', `DB_NAME 默认值必须小写：${dbName.default}`);
  }

  // R7 CI 变量必须在契约内
  const ciOccurrences = occurrences.filter((o) => o.kind === 'ci');
  for (const occ of ciOccurrences) {
    if (!vars.has(occ.name)) add('CI_UNREGISTERED', 'ci.yml', `CI env 未登记：${occ.name}`);
  }

  // R8 示例覆盖：.env.example 是配置契约的唯一人工入口，非 CI 专用变量必须出现
  const exampleNames = new Set(collectPlaceholders(files['.env.example'] || '', 'env').map((o) => o.name));
  for (const v of contract.variables || []) {
    const scopes = v.scope || [];
    if (scopes.length > 0 && scopes.every((s) => s === 'ci')) continue;
    if (!exampleNames.has(v.name)) {
      add('EXAMPLE_MISSING', '.env.example', `契约变量未在示例中登记：${v.name}`);
    }
  }

  return findings;
}

function selfTest() {
  const assert = (cond, msg) => {
    if (!cond) throw new Error(`self-test failed: ${msg}`);
  };

  const p1 = collectPlaceholders('a: ${FOO:bar}', 'yaml');
  assert(p1.length === 1 && p1[0].name === 'FOO' && p1[0].value === 'bar', '解析 ${VAR:default}');
  const p2 = collectPlaceholders('a: ${FOO:${nested:}}', 'yaml');
  assert(p2.length === 1 && p2[0].name === 'FOO' && p2[0].value === undefined, '嵌套占位符只登记变量名');
  const p3 = collectPlaceholders('a: ${FOO:?必填}', 'compose');
  assert(p3.length === 1 && p3[0].value === undefined, 'compose :? 视为无默认值');
  const p4 = collectPlaceholders('A=1\n# B=2\n', 'env');
  assert(p4.length === 1 && p4[0].name === 'A', '.env.example 忽略注释');
  const p5 = collectPlaceholders('ENV TZ=Asia/Shanghai \\\n    JAVA_OPTS="-Xmx1g"', 'dockerfile');
  assert(p5.length === 2 && p5[1].name === 'JAVA_OPTS', 'Dockerfile ENV 解析');

  const baseFiles = {
    'config/env-contract.json': JSON.stringify({
      variables: [
        { name: 'FOO', default: 'bar', scope: ['backend'], strict: true },
        { name: 'MANAGEMENT_SERVER_PORT', default: '8081', scope: ['backend'], strict: true },
        { name: 'MANAGEMENT_EXPOSURE_INCLUDE', default: 'health,info', profileDefaults: { prod: 'health,info' }, scope: ['backend'], strict: true },
        { name: 'DB_NAME', default: 'yu-cjlujwc', scope: ['backend'], strict: true }
      ]
    }),
    'yu-admin/src/main/resources/application.yml':
      'foo: ${FOO:bar}\nmanagement:\n  server:\n    port: ${MANAGEMENT_SERVER_PORT:8081}\n  exposure: ${MANAGEMENT_EXPOSURE_INCLUDE:health,info}\ndb: ${DB_NAME:yu-cjlujwc}\n',
    'yu-admin/src/main/resources/application-dev.yml': '',
    'yu-admin/src/main/resources/application-test.yml': '',
    'yu-admin/src/main/resources/application-prod.yml': 'management:\n  exposure: ${MANAGEMENT_EXPOSURE_INCLUDE:health,info}\n',
    'yu-admin/src/main/resources/application-druid.yml': '',
    'yu-admin/src/test/resources/application-it.yml': '',
    'yu-admin/src/main/resources/logback.xml': '',
    'docker-compose.yml': '',
    'docker-compose.prod.yml': '',
    '.env.example':
      'FOO=bar\nMANAGEMENT_SERVER_PORT=8081\nMANAGEMENT_EXPOSURE_INCLUDE=health,info\nDB_NAME=yu-cjlujwc\n',
    Dockerfile: '',
    '.github/workflows/ci.yml': ''
  };
  const exists = () => true;

  const clean = checkAll({ root: '', files: baseFiles, exists });
  assert(clean.length === 0, `干净夹具不应有 finding，实际：${JSON.stringify(clean)}`);

  const unknown = { ...baseFiles, '.env.example': 'FOO=bar\nUNKNOWN=1\n' };
  assert(checkAll({ root: '', files: unknown, exists }).some((f) => f.code === 'UNREGISTERED'), '未登记变量必须报红');

  const mismatch = { ...baseFiles, 'yu-admin/src/main/resources/application.yml': 'foo: ${FOO:baz}\n' };
  assert(checkAll({ root: '', files: mismatch, exists }).some((f) => f.code === 'DEFAULT_MISMATCH'), '默认值不一致必须报红');

  const missingProfile = { ...baseFiles, 'yu-admin/src/main/resources/application-test.yml': null };
  assert(
    checkAll({ root: '', files: missingProfile, exists: (p) => p !== 'yu-admin/src/main/resources/application-test.yml' })
      .some((f) => f.code === 'PROFILE_FILE_MISSING'),
    '缺少 profile 文件必须报红'
  );

  const exampleGap = { ...baseFiles, '.env.example': 'FOO=bar\nMANAGEMENT_SERVER_PORT=8081\n' };
  const gapFindings = checkAll({ root: '', files: exampleGap, exists });
  assert(
    gapFindings.some((f) => f.code === 'EXAMPLE_MISSING' && /MANAGEMENT_EXPOSURE_INCLUDE/.test(f.message)),
    '.env.example 漏登记契约变量必须报红（R8）'
  );

  const ciOnlyContract = {
    'config/env-contract.json': JSON.stringify({
      variables: [
        { name: 'FOO', default: 'bar', scope: ['backend'], strict: true },
        { name: 'CI_ONLY', default: '', scope: ['ci'], strict: false }
      ]
    }),
    'yu-admin/src/main/resources/application.yml': 'foo: ${FOO:bar}\n',
    'yu-admin/src/main/resources/application-dev.yml': '',
    'yu-admin/src/main/resources/application-test.yml': '',
    'yu-admin/src/main/resources/application-prod.yml': '',
    'yu-admin/src/main/resources/application-druid.yml': '',
    'yu-admin/src/test/resources/application-it.yml': '',
    'yu-admin/src/main/resources/logback.xml': '',
    'docker-compose.yml': '',
    'docker-compose.prod.yml': '',
    '.env.example': 'FOO=bar\n',
    Dockerfile: '',
    '.github/workflows/ci.yml': ''
  };
  assert(
    !checkAll({ root: '', files: ciOnlyContract, exists }).some((f) => f.code === 'EXAMPLE_MISSING'),
    'CI 专用变量不应要求出现在 .env.example（R8 豁免）'
  );

  console.log('config-contract-check self-test: PASS (10 例)');
}

function main() {
  if (process.argv.includes('--self-test')) {
    selfTest();
    return;
  }

  const files = {};
  for (const src of SOURCES) files[src.file] = readText(ROOT, src.file);
  files['config/env-contract.json'] = readText(ROOT, 'config/env-contract.json');

  const findings = checkAll({
    root: ROOT,
    files,
    exists: (rel) => fs.existsSync(path.join(ROOT, rel))
  });

  if (findings.length === 0) {
    console.log(`config-contract-check: PASS（${files['config/env-contract.json'] ? JSON.parse(files['config/env-contract.json']).variables.length : 0} 个变量）`);
    return;
  }

  for (const f of findings) {
    console.error(`[FAIL] ${f.code} ${f.file} :: ${f.message}`);
  }
  console.error(`config-contract-check: FAIL（${findings.length} 项）`);
  process.exit(1);
}

main();
