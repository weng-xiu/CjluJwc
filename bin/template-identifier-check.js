#!/usr/bin/env node
/**
 * 模板标识符门禁（U3 收口）：防止「模板绑定模块级 import，实例上根本没有该属性」。
 *
 * 背景：Vue 2/3 的 Options API 模板只能解析到**组件实例**上的属性（data / computed /
 * methods / props / mixin 提供项）。`<script>` 顶层 import 进来的函数属于模块作用域，
 * 模板里直接写 `:add-api="addQuestion"` 或 `@click="handleExport"` 会渲染成 undefined，
 * 且 Vue 只在开发态打一条 "was accessed during render but is not defined" 告警——
 * 生产构建不报错、页面看着正常、点到按钮才发现没反应，这类静默失效靠评审很难发现。
 *
 * 本脚本把这类接入失误变成可执行的检查，规则刻意保守（只抓能确证的一类）：
 *   FAIL：模板里某个属性的值是一个**裸标识符**（整值只有这个名字，如 `:add-api="foo"`
 *         `@click="bar"`），该标识符出现在 `<script>` 的 import 语句里，并且在脚本其余
 *         部分（去掉 import 后）一次都没出现 —— 说明它没有被挂到 data/computed/methods，
 *         模板必然取不到。
 * 只要脚本里有任何一处引用（`methods: { foo }`、`data() { return { foo } }`、
 * `this.foo = foo` 等），就视为已声明，不报——宁可漏报也不制造噪声。
 *
 * 不检查（避免误报，另由 vue 编译告警兜底）：
 *   - `<script setup>` 页面（编译期自动暴露顶层绑定）；
 *   - 复杂表达式（`a.b`、`fn(x)`、三元、模板字符串）——只认整值裸标识符；
 *   - v-for 别名、插槽作用域变量（它们不是 import，按上面的口径天然不会命中）。
 *
 * 用法：
 *   node bin/template-identifier-check.js            # 全量扫描
 *   node bin/template-identifier-check.js --json     # 机器可读
 *   node bin/template-identifier-check.js --paths a.vue b.vue
 */
'use strict';
const fs = require('fs');
const path = require('path');

const ROOT = path.resolve(__dirname, '..');
const ROOTS = [
  'yu-ui/src',
  'yu-ui-vue3/src',
  'yu-portal-ui/src',
  'yu-portal-ui-vue3/src'
];

const argv = process.argv.slice(2);
const asJson = argv.includes('--json');

function pathArgs() {
  const i = argv.indexOf('--paths');
  if (i < 0) return [];
  const out = [];
  for (let k = i + 1; k < argv.length; k++) {
    if (argv[k].startsWith('--')) break;
    out.push(path.resolve(ROOT, argv[k]));
  }
  return out;
}

function walk(dir, out) {
  if (!fs.existsSync(dir)) return out;
  fs.readdirSync(dir, { withFileTypes: true }).forEach((e) => {
    const p = path.join(dir, e.name);
    if (e.isDirectory()) {
      if (e.name === 'node_modules' || e.name === 'dist') return;
      walk(p, out);
    } else if (e.name.endsWith('.vue')) {
      out.push(p);
    }
  });
  return out;
}

/** 取 SFC 顶层 template 段（只取第一段，够用且不会把 <template #slot> 当成根） */
function templateBlock(text) {
  const start = text.indexOf('<template');
  if (start < 0) return '';
  const open = text.indexOf('>', start);
  if (open < 0) return '';
  // 用配对计数找到与之匹配的 </template>，避免内层插槽 template 提前截断
  const re = /<template[\s>]|<\/template>/g;
  re.lastIndex = open + 1;
  let depth = 1;
  let m;
  while ((m = re.exec(text))) {
    depth += m[0] === '</template>' ? -1 : 1;
    if (depth === 0) return text.slice(open + 1, m.index);
  }
  return '';
}

function scriptBlock(text) {
  const m = text.match(/<script[^>]*>([\s\S]*?)<\/script>/);
  return m ? { body: m[1], setup: /<script[^>]*\bsetup\b[^>]*>/.test(text) } : { body: '', setup: false };
}

/** 提取 import 语句引入的本名集合（默认导入 / 命名导入 / 别名导入） */
function importedNames(body) {
  const names = new Set();
  const re = /import\s+([\s\S]*?)\s+from\s+['"][^'"]+['"]/g;
  let m;
  while ((m = re.exec(body))) {
    const clause = m[1];
    // default import：`Foo` 或 `Foo, { bar }`
    const def = clause.match(/^\s*([A-Za-z_$][\w$]*)/);
    if (def) names.add(def[1]);
    const braces = clause.match(/\{([\s\S]*?)\}/);
    if (braces) {
      braces[1].split(',').forEach((part) => {
        const seg = part.trim();
        if (!seg) return;
        const alias = seg.split(/\s+as\s+/);
        const local = (alias[1] || alias[0]).trim();
        if (/^[A-Za-z_$][\w$]*$/.test(local)) names.add(local);
      });
    }
  }
  return names;
}

/** 收集模板里"整值就是裸标识符"的绑定：属性名 + 标识符 */
function bareBindings(tpl) {
  const hits = [];
  const re = /(?:^|\s)((?::|@|v-)[\w:.-]*)\s*=\s*"([^"]*)"/g;
  let m;
  while ((m = re.exec(tpl))) {
    const attr = m[1];
    const value = m[2].trim();
    // v-for / v-slot 是声明而非引用，跳过
    if (/^v-(for|slot)/.test(attr)) continue;
    if (!/^[A-Za-z_$][\w$]*$/.test(value)) continue;
    if (value === 'true' || value === 'false' || value === 'null' || value === 'undefined') continue;
    hits.push({ attr, name: value });
  }
  return hits;
}

function checkFile(abs) {
  const text = fs.readFileSync(abs, 'utf8');
  const { body, setup } = scriptBlock(text);
  if (setup) return { file: abs, skipped: 'script-setup', fails: [] };
  const tpl = templateBlock(text);
  if (!tpl) return { file: abs, skipped: 'no-template', fails: [] };
  const imports = importedNames(body);
  if (!imports.size) return { file: abs, fails: [] };
  // 去掉 import 语句后的脚本正文：只要标识符在这里出现过，就认为已挂到实例/被引用
  const rest = body.replace(/import\s+[\s\S]*?\s+from\s+['"][^'"]+['"]/g, '');
  const fails = [];
  bareBindings(tpl).forEach((b) => {
    if (!imports.has(b.name)) return;
    const used = new RegExp('\\b' + b.name.replace(/\$/g, '\\$') + '\\b').test(rest);
    if (!used) fails.push(`${b.attr}="${b.name}"`);
  });
  const uniq = [...new Set(fails)];
  return { file: abs, fails: uniq };
}

function main() {
  const explicit = pathArgs();
  const files = explicit.length ? explicit : ROOTS.reduce((acc, r) => walk(path.join(ROOT, r), acc), []);
  const results = files.map(checkFile);
  const bad = results.filter((r) => r.fails && r.fails.length);

  if (asJson) {
    console.log(JSON.stringify({ scanned: files.length, failed: bad.length, results: bad }, null, 2));
  } else {
    bad.forEach((r) => {
      console.log(path.relative(ROOT, r.file));
      r.fails.forEach((f) => console.log('  FAIL 模板绑定取不到实例属性：' + f));
    });
    console.log(`\n模板标识符门禁：扫描 ${files.length} 个 .vue，FAIL ${bad.length} 个文件`);
  }
  process.exit(bad.length ? 1 : 0);
}

main();
