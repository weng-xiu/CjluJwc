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
 *  R7 FAIL：OA 公文、公告、会议纪要的 Controller/Service 写入口未执行富文本清洗；
 *  R8 FAIL：会议纪要前后端字段不是 content，或双栈页面仍使用 minutesContent；
 *  R9 FAIL：高亮等豁免 v-html 的方法未先做 HTML 转义（escapeHtml/highlightKeyword）；
 *  R10 FAIL：四栈 utils/highlight.js 缺失或实现发生漂移。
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
const SAFE_OUTPUT_CALL = /(?:escapeHtml|highlightKeyword|sanitizeRichText)\s*\(/
// 代码高亮走 highlight.js：highlight() 返回的 HTML 已做实体转义，单独登记理由。
const OUTPUT_SANITIZER_OVERRIDES = new Map([
  ['yu-ui/src/views/tool/gen/index.vue', /hljs\.highlight\s*\(/],
  ['yu-ui-vue3/src/views/tool/gen/index.vue', /hljs\.highlight\s*\(/]
]);
const BACKEND_SANITIZERS = [
  {
    file: 'yu-oa/src/main/java/com/yu/oa/controller/OaDocumentController.java',
    methods: ['add', 'edit'],
    statement: /\boaDocument\.setContent\(\s*RichTextSanitizer\.sanitize\(\s*oaDocument\.getContent\(\s*\)\s*\)\s*\)/
  },
  {
    file: 'yu-oa/src/main/java/com/yu/oa/controller/OaNoticeController.java',
    methods: ['add', 'edit'],
    statement: /\boaNotice\.setNoticeContent\(\s*RichTextSanitizer\.sanitize\(\s*oaNotice\.getNoticeContent\(\s*\)\s*\)\s*\)/
  },
  {
    file: 'yu-oa/src/main/java/com/yu/oa/controller/OaMeetingController.java',
    methods: ['saveMinutes'],
    statement: /\bminutes\.setContent\(\s*RichTextSanitizer\.sanitize\(\s*minutes\.getContent\(\s*\)\s*\)\s*\)/
  },
  {
    file: 'yu-oa/src/main/java/com/yu/oa/service/impl/OaDocumentServiceImpl.java',
    methods: ['insertOaDocument', 'updateOaDocument'],
    statement: /\boaDocument\.setContent\(\s*RichTextSanitizer\.sanitize\(\s*oaDocument\.getContent\(\s*\)\s*\)\s*\)/
  },
  {
    file: 'yu-oa/src/main/java/com/yu/oa/service/impl/OaNoticeServiceImpl.java',
    methods: ['insertOaNotice', 'updateOaNotice'],
    statement: /\boaNotice\.setNoticeContent\(\s*RichTextSanitizer\.sanitize\(\s*oaNotice\.getNoticeContent\(\s*\)\s*\)\s*\)/
  },
  {
    file: 'yu-oa/src/main/java/com/yu/oa/service/impl/OaMeetingServiceImpl.java',
    methods: ['saveMinutes'],
    statement: /\bminutes\.setContent\(\s*RichTextSanitizer\.sanitize\(\s*minutes\.getContent\(\s*\)\s*\)\s*\)/
  }
];
const MEETING_VIEWS = [
  'yu-ui/src/views/oa/meeting/index.vue',
  'yu-ui-vue3/src/views/oa/meeting/index.vue'
];
const MEETING_MINUTES_DOMAIN = 'yu-oa/src/main/java/com/yu/oa/domain/OaMeetingMinutes.java';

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

/** 去除 Java 注释但保留换行与字符串字面量，避免注释里的清洗调用骗过门禁。 */
function stripJavaComments(source) {
  let output = '';
  let quote = null;
  let escaped = false;
  let lineComment = false;
  let blockComment = false;

  for (let index = 0; index < source.length; index++) {
    const character = source[index];
    const next = source[index + 1];
    if (lineComment) {
      output += character === '\n' ? '\n' : ' ';
      if (character === '\n') lineComment = false;
      continue;
    }
    if (blockComment) {
      if (character === '*' && next === '/') {
        output += '  ';
        index++;
        blockComment = false;
      } else {
        output += character === '\n' ? '\n' : ' ';
      }
      continue;
    }
    if (quote) {
      output += character;
      if (escaped) escaped = false;
      else if (character === '\\') escaped = true;
      else if (character === quote) quote = null;
      continue;
    }
    if (character === '/' && next === '/') {
      output += '  ';
      index++;
      lineComment = true;
      continue;
    }
    if (character === '/' && next === '*') {
      output += '  ';
      index++;
      blockComment = true;
      continue;
    }
    if (character === '"' || character === "'") quote = character;
    output += character;
  }
  return output;
}

/** 提取指定方法体；找不到方法或大括号不闭合时返回 null。Java 方法与 JS 对象方法通用。 */
function methodBody(source, methodName) {
  const signature = new RegExp('\\b' + methodName + '\\s*\\([^)]*\\)\\s*\\{');
  const match = signature.exec(source);
  if (!match) return null;

  const bodyStart = match.index + match[0].length;
  let depth = 1;
  let quote = null;
  let escaped = false;
  for (let index = bodyStart; index < source.length; index++) {
    const character = source[index];
    if (quote) {
      if (escaped) escaped = false;
      else if (character === '\\') escaped = true;
      else if (character === quote) quote = null;
      continue;
    }
    if (character === '"' || character === "'") {
      quote = character;
    } else if (character === '{') {
      depth++;
    } else if (character === '}') {
      depth--;
      if (depth === 0) return source.slice(bodyStart, index);
    }
  }
  return null;
}

function backendSanitizerIssue(source, methodName, statement) {
  const body = methodBody(stripJavaComments(source), methodName);
  if (!body) return '方法缺失或方法体不完整';
  return statement.test(body) ? null : '方法未在写入前调用 RichTextSanitizer.sanitize';
}

/** R9：豁免 v-html 的高亮方法必须在方法体内先做 HTML 转义。 */
function outputSanitizerIssue(relativePath, source, expression) {
  const signature = expression.match(/^([A-Za-z_$][\w$]*)\s*\(/)
  if (!signature) return '高亮表达式无法解析出方法名'
  const methodName = signature[1]
  const body = methodBody(source, methodName)
  if (!body) return `未找到方法 ${methodName}`
  const expectation = OUTPUT_SANITIZER_OVERRIDES.get(relativePath) || SAFE_OUTPUT_CALL
  return expectation.test(body) ? null : `${methodName} 未经过 escapeHtml/highlightKeyword 转义`
}

function meetingDomainValid(source) {
  const domain = stripJavaComments(source);
  return /\bprivate\s+String\s+content\s*;/.test(domain)
    && /\bString\s+getContent\s*\(\s*\)/.test(domain)
    && /\bvoid\s+setContent\s*\(\s*String\s+content\s*\)/.test(domain)
    && !/\bminutesContent\b/.test(domain);
}

function meetingViewValid(source) {
  const requiredBindings = [
    /v-model\s*=\s*["']minutesForm\.content["']/,
    /v-if\s*=\s*["']viewForm\.minutes\s*&&\s*viewForm\.minutes\.content["']/,
    /:content\s*=\s*["']viewForm\.minutes\.content["']/,
    /\bcontent\s*:\s*row\.minutes\s*\?\s*row\.minutes\.content\s*:\s*undefined/
  ];
  return !/\bminutesContent\b/.test(source) && requiredBindings.every(pattern => pattern.test(source));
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

  const javaSource = 'public class Sample { public int add(String value) { if (value != null) { return "}".length(); } return 0; }'
    + ' public int edit() { return "https://example.test".length(); } }';
  assert.strictEqual(methodBody(stripJavaComments(javaSource), 'add').trim(),
    'if (value != null) { return "}".length(); } return 0;', 'Java 方法体提取应忽略字符串中的大括号');
  assert.ok(methodBody(stripJavaComments(javaSource), 'edit').includes('https://example.test'),
    'Java 注释剥离应保留字符串中的 //');
  assert.strictEqual(methodBody(stripJavaComments('/* public int add() { return 1; } */'), 'add'), null,
    '注释中的方法声明不应被识别');
  assert.strictEqual(methodBody('public int add() { return 1;', 'add'), null,
    '大括号不闭合的方法应判定为缺失');

  const documentStatement = BACKEND_SANITIZERS[0].statement;
  assert.strictEqual(backendSanitizerIssue('public int add() { oaDocument.setContent('
    + 'RichTextSanitizer.sanitize(oaDocument.getContent())); return 1; }', 'add', documentStatement), null,
    'R7 正例：写入口必须执行清洗');
  assert.ok(backendSanitizerIssue('public int add() { return 1; }', 'add', documentStatement),
    'R7 反例：缺少清洗必须判失败');
  assert.ok(backendSanitizerIssue('public int add() {'
    + ' // oaDocument.setContent(RichTextSanitizer.sanitize(oaDocument.getContent()));'
    + ' return 1; }', 'add', documentStatement),
    'R7 反例：注释中的清洗调用不得通过');

  const validDomain = 'private String content; public String getContent() { return content; }'
    + ' public void setContent(String content) { this.content = content; }';
  assert.ok(meetingDomainValid(validDomain), 'R8 正例：领域对象 content 字段与 getter/setter');
  assert.ok(!meetingDomainValid('private String minutesContent;'), 'R8 反例：旧字段 minutesContent 必须判失败');
  const validView = '<editor v-model="minutesForm.content" />'
    + '<template v-if="viewForm.minutes && viewForm.minutes.content">'
    + '<rich-text-view :content="viewForm.minutes.content" /></template>'
    + '<script>content: row.minutes ? row.minutes.content : undefined</script>';
  assert.ok(meetingViewValid(validView), 'R8 正例：双栈纪要编辑、回填与回显契约');
  assert.ok(!meetingViewValid(validView.replace(/minutesForm\.content/g, 'minutesForm.minutesContent')),
    'R8 反例：旧字段回退必须判失败');

  const safeHighlight = 'export default { methods: { highlightTitle(title) {'
    + ' return highlightKeyword(title, this.lastKeyword) } } }';
  assert.strictEqual(outputSanitizerIssue('yu-portal-ui/src/views/public/search.vue', safeHighlight,
    'highlightTitle(item.title)'), null, 'R9 正例：高亮方法先走 highlightKeyword 转义');
  assert.ok(outputSanitizerIssue('yu-portal-ui/src/views/public/search.vue',
    'export default { methods: { highlightTitle(title) { return title.replace(/x/, "y") } } }',
    'highlightTitle(item.title)'), 'R9 反例：直接拼 HTML 必须判失败');
  assert.ok(outputSanitizerIssue('yu-portal-ui/src/views/public/search.vue', safeHighlight,
    'highlightMissing(item.title)'), 'R9 反例：表达式指向不存在的方法必须判失败');
  assert.strictEqual(outputSanitizerIssue('yu-ui/src/views/tool/gen/index.vue',
    'export default { methods: { highlightedCode(code, key) {'
    + ' return hljs.highlight("java", code || "", true).value || "&nbsp;" } } }',
    'highlightedCode(value, key)'), null, 'R9 正例：hljs.highlight 输出已转义');

  console.error(`rich-text 门禁自测：${cases.length + 15} 个用例通过`);
}

const problems = [];
function report(rule, file, message) {
  problems.push({ rule, file, message });
}

const asJson = process.argv.includes('--json');
if (process.argv.includes('--self-test')) selfTest();

let scanned = 0;
let backendChecks = 0;
let meetingContractChecks = 0;
const utilitySources = [];
const highlightSources = [];
const vueSources = new Map();
PROJECTS.forEach(project => {
  const projectRoot = path.join(ROOT, project.name);
  const sourceRoot = path.join(projectRoot, 'src');
  const files = walk(sourceRoot, []);
  scanned += files.length;
  let usageCount = 0;

  files.forEach(filePath => {
    const relativePath = path.relative(ROOT, filePath).replace(/\\/g, '/');
    const source = read(filePath);
    vueSources.set(relativePath, source);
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

  const highlightPath = path.join(sourceRoot, 'utils', 'highlight.js');
  if (!fs.existsSync(highlightPath)) {
    report('R10', path.relative(ROOT, highlightPath).replace(/\\/g, '/'), '四栈高亮工具缺失');
  } else {
    highlightSources.push({ project: project.name, source: read(highlightPath) });
  }
});

if (utilitySources.length === PROJECTS.length) {
  const baseline = utilitySources[0].source;
  utilitySources.slice(1).forEach(item => {
    if (item.source !== baseline) {
      report('R5', `${item.project}/src/utils/richText.js`, '与 yu-ui 的清洗实现不一致');
    }
  });
}

if (highlightSources.length > 0) {
  const baseline = highlightSources[0].source;
  highlightSources.slice(1).forEach(item => {
    if (item.source !== baseline) {
      report('R10', `${item.project}/src/utils/highlight.js`, '与 yu-ui 的高亮实现不一致');
    }
  });
}

ALLOWED_DIRECTIVES.forEach((expressions, relativePath) => {
  // RichTextView 的 sanitizedContent 由 R2 直接校验组件实现，无需再走方法体检查。
  if (/\/components\/RichTextView\/index\.vue$/.test(relativePath)) return;
  const source = vueSources.get(relativePath);
  if (!source) {
    report('R9', relativePath, '豁免清单指向的 .vue 不存在');
    return;
  }
  expressions.forEach(expression => {
    const issue = outputSanitizerIssue(relativePath, source, expression);
    if (issue) report('R9', relativePath, `v-html="${expression}" ${issue}`);
  });
});

BACKEND_SANITIZERS.forEach(contract => {
  const filePath = path.join(ROOT, contract.file);
  if (!fs.existsSync(filePath)) {
    report('R7', contract.file, 'OA 富文本写入链路文件缺失');
    return;
  }
  const source = read(filePath);
  contract.methods.forEach(methodName => {
    backendChecks++;
    const issue = backendSanitizerIssue(source, methodName, contract.statement);
    if (issue) report('R7', contract.file, `${methodName} ${issue}`);
  });
});

const domainPath = path.join(ROOT, MEETING_MINUTES_DOMAIN);
if (!fs.existsSync(domainPath)) {
  report('R8', MEETING_MINUTES_DOMAIN, '会议纪要领域对象缺失');
} else {
  meetingContractChecks++;
  if (!meetingDomainValid(read(domainPath))) {
    report('R8', MEETING_MINUTES_DOMAIN, '会议纪要字段契约必须为 content，且提供对应 getter/setter');
  }
}

MEETING_VIEWS.forEach(relativePath => {
  const filePath = path.join(ROOT, relativePath);
  if (!fs.existsSync(filePath)) {
    report('R8', relativePath, '会议纪要页面缺失');
    return;
  }
  meetingContractChecks++;
  if (!meetingViewValid(read(filePath))) {
    report('R8', relativePath, '纪要编辑、回填与回显必须统一使用 content，不得使用 minutesContent');
  }
});

if (asJson) {
  console.log(JSON.stringify({ scanned, backendChecks, meetingContractChecks, fails: problems.length, problems }, null, 2));
} else {
  problems.forEach(problem => {
    console.log(`[FAIL] ${problem.rule} ${problem.file}\n      ${problem.message}`);
  });
  console.log(`\nrich-text 契约检查：扫描 ${scanned} 个 .vue、${backendChecks} 个后端写入口、${meetingContractChecks} 个纪要契约，FAIL ${problems.length} 条`);
  if (problems.length) console.log('结论：存在未受控富文本输出、写入旁路或双栈契约漂移，需修复后合入');
}
process.exitCode = problems.length ? 1 : 0;
