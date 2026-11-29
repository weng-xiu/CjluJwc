#!/usr/bin/env node
/**
 * 富文本输出契约门禁（S-2 前端输出侧防线）
 *
 * 业务正文只能经 RichTextView 清洗后渲染；搜索高亮与代码高亮属于已确认的非富文本用途，
 * 按“文件 + 表达式”精确豁免。门禁同时校验四栈组件、工具、全局注册、依赖版本与实现一致性，
 * 防止某一边栈被漏改或后续重新退回 v-html 直出。
 *
 * 规则：
 *  R1 FAIL：业务 .vue 出现未豁免的 v-html，或 directive 写法无法解析；
 *  R2 FAIL：RichTextView 没有使用 sanitizeRichText(this.content)；
 *  R3 FAIL：四栈 main.js 未全局注册 RichTextView；
 *  R4 FAIL：DOMPurify 未精确锁定为 3.5.0（Vue3 lock 同步校验）；
 *  R5 FAIL：四份 richText.js 实现发生漂移；
 *  R6 FAIL：RichTextView 接入数量低于当前业务基线（防止整段回退）。
 *
 * 用法：
 *  node bin/rich-text-contract-check.js --self-test
 *  node bin/rich-text-contract-check.js --json
 */
'use strict';

const assert = require('assert');
const fs = require('fs');
const path = require('path');

const ROOT = path.resolve(__dirname, '..');
const PROJECTS = [
  { name: 'yu-ui', minimumUsages: 6 },
  { name: 'yu-ui-vue3', minimumUsages: 6 },
  { name: 'yu-portal-ui', minimumUsages: 2 },
  { name: 'yu-portal-ui-vue3', minimumUsages: 2 }
];
const ALLOWED_DIRECTIVES = new Map([
  ['yu-ui/src/components/RichTextView/index.vue', new Set(['sanitizedContent'])],
  ['yu-ui-vue3/src/components/RichTextView/index.vue', new Set(['sanitizedContent'])],
  ['yu-portal-ui/src/components/RichTextView/index.vue', new Set(['sanitizedContent'])],
  ['yu-portal-ui-vue3/src/components/RichTextView/index.vue', new Set(['sanitizedContent'])],
  ['yu-ui/src/views/tool/gen/index.vue', new Set(['highlightedCode(value, key)'])],
  ['yu-ui-vue3/src/views/tool/gen/index.vue', new Set(['highlightedCode(value, key)'])],
  ['yu-ui/src/components/HeaderSearch/index.vue', new Set(["highlightText(item.title.join(' / '))", 'highlightText(item.path)'])],
  ['yu-portal-ui/src/views/public/search.vue', new Set(['highlightTitle(item.title)', 'highlightSummary(item.summary)'])],
  ['yu-portal-ui-vue3/src/views/public/search.vue', new Set(['highlightTitle(item.title)', 'highlightSummary(item.summary)'])]
]);

function normalize(text) {
  return text.replace(/\r\n/g, '\n');
}

function maskComments(text) {
  return text.replace(/<!--[\s\S]*?-->/g, comment => comment.replace(/[^\r\n]/g, ' '));
}

/** 提取最外层 template 内容区间，支持 Vue2/Vue3 的嵌套具名 template。 */
function templateRange(source) {
  const tagPattern = /<template\b[^>]*>|<\/template>/g;
  let depth = 0;
  let contentStart = -1;
  let match;
  while ((match = tagPattern.exec(source)) !== null) {
    if (match[0].startsWith('</')) {
      depth--;
      if (depth === 0 && contentStart >= 0) {
        return { start: contentStart, end: match.index };
      }
    } else {
      if (depth === 0) contentStart = tagPattern.lastIndex;
      depth++;
    }
  }
  return null;
}

function findUnsafeDirectives(relativePath, source) {
  const range = templateRange(source);
  if (!range) return [];

  const template = maskComments(source.slice(range.start, range.end));
  const allowedExpressions = ALLOWED_DIRECTIVES.get(relativePath) || new Set();
  const directivePattern = /\bv-html\b/g;
  const issues = [];
  let match;
  while ((match = directivePattern.exec(template)) !== null) {
    const tail = template.slice(match.index + match[0].length);
    const binding = tail.match(/^\s*=\s*(?:"([^"]*)"|'([^']*)')/);
    const expression = binding ? (binding[1] === undefined ? binding[2] : binding[1]).trim() : '';
    if (!binding || !allowedExpressions.has(expression)) {
      const line = normalize(source.slice(0, range.start + match.index)).split('\n').length;
      issues.push({ line, expression: expression || '(无法解析)' });
    }
  }
  return issues;
}

function walk(dir, output) {
  if (!fs.existsSync(dir)) return output;
  fs.readdirSync(dir, { withFileTypes: true }).forEach(entry => {
    if (entry.name === 'node_modules' || entry.name === 'dist') return;
    const filePath = path.join(dir, entry.name);
    if (entry.isDirectory()) {
      walk(filePath, output);
    } else if (entry.name.endsWith('.vue')) {
      output.push(filePath);
    }
  });
  return output;
}

function read(filePath) {
  return normalize(fs.readFileSync(filePath, 'utf8'));
}

function selfTest() {
  const cases = [
    ['yu-ui/src/components/RichTextView/index.vue', '<template><div v-html="sanitizedContent" /></template>', 0],
    ['yu-portal-ui/src/views/public/search.vue', '<template><h3 v-html="highlightTitle(item.title)" /></template>', 0],
    ['yu-ui/src/views/oa/notice/index.vue', '<template><div v-html="viewForm.noticeContent" /></template>', 1],
    ['yu-ui/src/components/RichTextView/index.vue', '<template><div v-html="content" /></template>', 1],
    ['yu-ui/src/views/oa/notice/index.vue', '<template><div v-html /></template>', 1],
    ['yu-ui/src/views/oa/notice/index.vue', '<template><template #default><div v-html="row.content" /></template></template>', 1],
    ['yu-ui/src/views/oa/notice/index.vue', '<template><!-- <div v-html="row.content" /> --><p>正文</p></template>', 0]
  ];
  cases.forEach(([file, source, expected], index) => {
    assert.strictEqual(findUnsafeDirectives(file, source).length, expected, `自测 T${index + 1}：${file}`);
  });
  console.error(`rich-text 门禁自测：${cases.length} 个用例通过`);
}

const problems = [];
function report(rule, file, message) {
  problems.push({ rule, file, message });
}

const asJson = process.argv.includes('--json');
if (process.argv.includes('--self-test')) selfTest();

let scanned = 0;
const utilitySources = [];
PROJECTS.forEach(project => {
  const projectRoot = path.join(ROOT, project.name);
  const sourceRoot = path.join(projectRoot, 'src');
  const files = walk(sourceRoot, []);
  scanned += files.length;
  let usageCount = 0;

  files.forEach(filePath => {
    const relativePath = path.relative(ROOT, filePath).replace(/\\/g, '/');
    const source = read(filePath);
    const range = templateRange(source);
    const template = range ? maskComments(source.slice(range.start, range.end)) : '';
    usageCount += (template.match(/<rich-text-view\b/g) || []).length;
    findUnsafeDirectives(relativePath, source).forEach(issue => {
      report('R1', `${relativePath}:${issue.line}`, `v-html="${issue.expression}" 未在富文本/高亮豁免清单中`);
    });
  });

  if (usageCount < project.minimumUsages) {
    report('R6', `${project.name}/src`, `RichTextView 接入数为 ${usageCount}，低于基线 ${project.minimumUsages}`);
  }

  const componentPath = path.join(sourceRoot, 'components', 'RichTextView', 'index.vue');
  const utilityPath = path.join(sourceRoot, 'utils', 'richText.js');
  const mainPath = path.join(sourceRoot, 'main.js');
  const packagePath = path.join(projectRoot, 'package.json');

  [componentPath, utilityPath, mainPath, packagePath].forEach(filePath => {
    if (!fs.existsSync(filePath)) {
      report('R2', path.relative(ROOT, filePath).replace(/\\/g, '/'), 'RichTextView 接入必需文件缺失');
    }
  });
  if (!fs.existsSync(componentPath) || !fs.existsSync(utilityPath) || !fs.existsSync(mainPath)) return;

  const component = read(componentPath);
  if (!/v-html\s*=\s*["']sanitizedContent["']/.test(component) ||
      !/sanitizeRichText\s*\(\s*this\.content\s*\)/.test(component)) {
    report('R2', path.relative(ROOT, componentPath).replace(/\\/g, '/'), '组件未通过 sanitizeRichText(this.content) 输出');
  }

  const main = read(mainPath);
  if (!/\.component\s*\(\s*["']RichTextView["']\s*,\s*RichTextView\s*\)/.test(main)) {
    report('R3', path.relative(ROOT, mainPath).replace(/\\/g, '/'), 'main.js 未全局注册 RichTextView');
  }

  const packageJson = JSON.parse(read(packagePath));
  const dompurifyVersion = packageJson.dependencies && packageJson.dependencies.dompurify;
  if (dompurifyVersion !== '3.5.0') {
    report('R4', path.relative(ROOT, packagePath).replace(/\\/g, '/'), `dompurify 必须精确锁定为 3.5.0（当前为 ${dompurifyVersion || '缺失'}）`);
  }

  if (project.name.endsWith('-vue3')) {
    const lockPath = path.join(projectRoot, 'package-lock.json');
    if (!fs.existsSync(lockPath)) {
      report('R4', path.relative(ROOT, lockPath).replace(/\\/g, '/'), 'Vue3 工程缺少 package-lock.json');
    } else {
      const lock = JSON.parse(read(lockPath));
      const lockedVersion = lock.packages && lock.packages['node_modules/dompurify'] && lock.packages['node_modules/dompurify'].version;
      if (lockedVersion !== '3.5.0') {
        report('R4', path.relative(ROOT, lockPath).replace(/\\/g, '/'), `lock 中 dompurify 版本为 ${lockedVersion || '缺失'}`);
      }
    }
  }

  utilitySources.push({ project: project.name, source: read(utilityPath) });
});

if (utilitySources.length === PROJECTS.length) {
  const baseline = utilitySources[0].source;
  utilitySources.slice(1).forEach(item => {
    if (item.source !== baseline) {
      report('R5', `${item.project}/src/utils/richText.js`, '与 yu-ui 的清洗实现不一致');
    }
  });
}

if (asJson) {
  console.log(JSON.stringify({ scanned, fails: problems.length, problems }, null, 2));
} else {
  problems.forEach(problem => {
    console.log(`[FAIL] ${problem.rule} ${problem.file}\n      ${problem.message}`);
  });
  console.log(`\nrich-text 契约检查：扫描 ${scanned} 个 .vue，FAIL ${problems.length} 条`);
  if (problems.length) console.log('结论：存在未受控富文本输出或双栈契约漂移，需修复后合入');
}
process.exitCode = problems.length ? 1 : 0;
