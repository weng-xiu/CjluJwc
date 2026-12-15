#!/usr/bin/env node
/**
 * A-2 运行期隔离门禁：
 *   R1 主代码禁止裸线程 / 默认线程池（new Thread、Executors.new*、公共 ForkJoinPool、无执行器的 CompletableFuture）
 *   R2 ThreadPoolTaskExecutor 只允许在 ThreadPoolConfig 中创建，禁止业务代码另起池
 *   R3 所有业务池必须经 boundedExecutor(...) 声明且队列容量 > 0
 *   R4 运行期隔离配置必须在位：Quartz 自有线程池、Tomcat 线程池、batch 连接池
 *   R5 后台任务连接池路由必须在位：ThreadPoolConfig 切 BATCH、Quartz 注册 JobListener
 *
 * 用法：node bin/runtime-isolation-scan.js
 * 退出码：0 通过 / 1 违规
 */
'use strict';

const fs = require('fs');
const path = require('path');

const ROOT = path.resolve(__dirname, '..');
const MODULES = ['yu-admin', 'yu-aem', 'yu-brm', 'yu-common', 'yu-dis', 'yu-framework',
  'yu-generator', 'yu-oa', 'yu-portal', 'yu-quartz', 'yu-sam', 'yu-system', 'yu-tpm'];
const THREAD_POOL_CONFIG = 'yu-framework/src/main/java/com/yu/framework/config/ThreadPoolConfig.java';
const QUARTZ_CONFIG = 'yu-admin/src/main/java/com/yu/web/core/config/QuartzBatchDataSourceConfig.java';

function walk(dir, out) {
  let ents;
  try { ents = fs.readdirSync(dir, { withFileTypes: true }); } catch (e) { return out; }
  for (const e of ents) {
    const f = path.join(dir, e.name);
    if (e.isDirectory()) walk(f, out);
    else if (f.endsWith('.java')) out.push(f);
  }
  return out;
}

const violations = [];
const files = [];
for (const mod of MODULES) {
  for (const file of walk(path.join(ROOT, mod, 'src', 'main', 'java'), [])) {
    const rel = path.relative(ROOT, file).split(path.sep).join('/');
    const src = fs.readFileSync(file, 'utf8');
    files.push({ rel, src });
    const lines = src.split('\n');
    lines.forEach((line, i) => {
      if (/runtime-isolation-ok:/.test(line) || (i > 0 && /runtime-isolation-ok:/.test(lines[i - 1]))) return;
      const where = `${rel}:${i + 1}`;
      if (/new\s+Thread\s*\(/.test(line)) violations.push(`R1 ${where} 裸线程 new Thread`);
      if (/Executors\.new\w+/.test(line)) violations.push(`R1 ${where} 默认线程池 Executors.new*`);
      if (/ForkJoinPool\.commonPool/.test(line)) violations.push(`R1 ${where} 公共 ForkJoinPool`);
      if (/CompletableFuture\.(runAsync|supplyAsync)\([^,)]*\)/.test(line)) {
        violations.push(`R1 ${where} CompletableFuture 未显式指定执行器`);
      }
      if (/new\s+ThreadPoolTaskExecutor\s*\(/.test(line) && rel !== THREAD_POOL_CONFIG) {
        violations.push(`R2 ${where} 业务代码另起 ThreadPoolTaskExecutor（应集中到 ThreadPoolConfig）`);
      }
    });
  }
}

// R3：池定义必须有界
const poolConfig = files.find((f) => f.rel === THREAD_POOL_CONFIG);
if (!poolConfig) {
  violations.push(`R3 缺少 ${THREAD_POOL_CONFIG}`);
} else {
  const pools = [...poolConfig.src.matchAll(/boundedExecutor\("([\w-]+)",\s*(\d+),\s*(\d+),\s*(\d+),\s*Overflow\.(ABORT|BACKPRESSURE)(?:,\s*(true|false))?\)/g)];
  if (pools.length < 5) violations.push(`R3 ThreadPoolConfig 池数量异常：${pools.length}（应含 lottery/export/ai/async-log/application）`);
  const names = new Set();
  for (const p of pools) {
    const [, name, core, max, queue] = p;
    if (Number(queue) <= 0) violations.push(`R3 池 ${name} 队列容量必须 > 0`);
    if (Number(core) <= 0 || Number(max) < Number(core)) violations.push(`R3 池 ${name} 线程数非法 core=${core} max=${max}`);
    if (names.has(name)) violations.push(`R3 池名重复：${name}`);
    names.add(name);
  }
  for (const required of ['lottery', 'export', 'ai', 'async-log', 'application']) {
    if (!names.has(required)) violations.push(`R3 缺少池定义：${required}`);
  }
  if (!/DataSourceType\.BATCH/.test(poolConfig.src)) {
    violations.push('R5 ThreadPoolConfig 未把后台池路由到 BATCH 数据源');
  }
}

// R4：配置在位
const appYml = fs.readFileSync(path.join(ROOT, 'yu-admin', 'src', 'main', 'resources', 'application.yml'), 'utf8');
const druidYml = fs.readFileSync(path.join(ROOT, 'yu-admin', 'src', 'main', 'resources', 'application-druid.yml'), 'utf8');
if (!/org\.quartz\.threadPool\.threadCount:\s*\$\{QUARTZ_THREAD_COUNT:\d+\}/.test(appYml)) {
  violations.push('R4 application.yml 缺少 Quartz 专用线程池 threadCount 配置');
}
if (!/server:[\s\S]*?tomcat:[\s\S]*?threads:[\s\S]*?max:\s*\d+/.test(appYml)) {
  violations.push('R4 application.yml 缺少 Tomcat 线程池 max 配置');
}
const batchBlock = druidYml.match(/\r?\n[ \t]{12}batch:\r?\n([\s\S]*?)(?=\r?\n[ \t]{12}\S+:|\r?\n[ \t]{8}\S+:|\s*$)/);
if (!batchBlock) {
  violations.push('R4 application-druid.yml 缺少 batch 后台连接池配置');
} else if (!/maxActive:\s*\$\{BATCH_DB_MAX_ACTIVE:\d+\}/.test(batchBlock[1])) {
  violations.push('R4 batch 连接池缺少 maxActive 上限');
}
if (!/maxActive:\s*\d+/.test(druidYml)) {
  violations.push('R4 主连接池缺少 maxActive 上限');
}

// R5：Quartz 监听器在位
const quartzFile = path.join(ROOT, QUARTZ_CONFIG);
if (!fs.existsSync(quartzFile)) {
  violations.push(`R5 缺少 ${QUARTZ_CONFIG}`);
} else if (!/setGlobalJobListeners/.test(fs.readFileSync(quartzFile, 'utf8'))) {
  violations.push('R5 Quartz 未注册批处理连接池 JobListener');
}

const poolSummary = poolConfig
  ? [...poolConfig.src.matchAll(/boundedExecutor\("([\w-]+)",\s*(\d+),\s*(\d+),\s*(\d+)/g)]
      .map((m) => `${m[1]}=${m[2]}/${m[3]}/${m[4]}`).join(', ')
  : 'none';
console.log(`运行期隔离扫描：${files.length} 个主代码文件；线程池 ${poolSummary}`);
if (violations.length) {
  console.error(`[FAIL] 运行期隔离门禁未通过（${violations.length} 处）：`);
  violations.forEach((v) => console.error('     ' + v));
  process.exit(1);
}
console.log('[OK] 运行期隔离门禁通过：线程池/连接池/Quartz 均按隔离基线配置。');
