#!/usr/bin/env node
/**
 * P-2：权宜学号回填（<原学号>-D<student_id> → 教务处确认的正式学号）
 *
 * 背景：sql/yangtze_seed_data.sql 存在 115 组 / 176 条撞号学号，V20261031_2 迁移已按
 * 「组内 student_id 升序，第 1 条保留，其余改为 <原学号>-D<student_id>」重编号。
 * 这 176 条是权宜编号，需在教务处给出正式学号后回填。本脚本负责：
 *   1) 校验对照表（存在性、格式、组内重复、与存量学号撞号、旧学号是否对得上）
 *   2) 默认 dry-run，只打印计划，不动任何文件
 *   3) --apply-seed 重写种子文件（保留原行尾与编码）
 *   4) --emit 生成 Flyway 迁移与回滚（幂等：WHERE 同时匹配 student_id 与旧学号）
 *
 * 用法：
 *   node bin/p2-student-no-backfill.js --map <对照表.csv>
 *   node bin/p2-student-no-backfill.js --map <对照表.csv> --apply-seed --emit
 *
 * 对照表格式（UTF-8 CSV，首行表头，列顺序固定）：
 *   student_id,old_student_no,new_student_no
 *   10001,2024001020101,2024001020101
 *   old_student_no 可留空；填了就必须与种子文件当前值一致，否则判为「对照表过期」。
 */
'use strict';

const fs = require('fs');
const path = require('path');

const SEED = path.join('sql', 'yangtze_seed_data.sql');
const MIGRATION_DIR = path.join('db', 'migration');
const ROLLBACK_DIR = path.join('db', 'rollback');

const args = process.argv.slice(2);
const argOf = name => {
  const i = args.indexOf(name);
  return i >= 0 ? args[i + 1] : null;
};
const mapFile = argOf('--map');
const applySeed = args.includes('--apply-seed');
const emit = args.includes('--emit');

if (!mapFile) {
  console.error('缺少 --map <对照表.csv>；模板见 bin/p2-student-no-map.template.csv');
  process.exit(2);
}
if (!fs.existsSync(mapFile)) {
  console.error(`对照表不存在：${mapFile}`);
  process.exit(2);
}

// ---------- 1. 读种子，建立 student_id → 当前学号 ----------
const seedRaw = fs.readFileSync(SEED, 'utf8');
const seedRows = new Map();
const seedNoToId = new Map();
const seedLine = /VALUES \((\d+),'([^']*)',/;
for (const line of seedRaw.split(/\r?\n/)) {
  if (!line.includes('`sam_student`')) continue;
  const m = line.match(seedLine);
  if (!m) continue;
  const id = m[1];
  const no = m[2];
  seedRows.set(id, no);
  if (no) {
    if (!seedNoToId.has(no)) seedNoToId.set(no, []);
    seedNoToId.get(no).push(id);
  }
}
if (seedRows.size === 0) {
  console.error(`未从 ${SEED} 解析到 sam_student 行，脚本与种子格式可能已漂移`);
  process.exit(2);
}

// ---------- 2. 读对照表 ----------
const csv = fs.readFileSync(mapFile, 'utf8').replace(/^\uFEFF/, '');
const lines = csv.split(/\r?\n/).filter(l => l.trim() !== '' && !l.trim().startsWith('#'));
if (lines.length < 2) {
  console.error('对照表为空（至少需要表头 + 1 行）');
  process.exit(2);
}
const header = lines[0].split(',').map(s => s.trim().toLowerCase());
const col = name => header.indexOf(name);
if (col('student_id') < 0 || col('new_student_no') < 0) {
  console.error(`表头必须包含 student_id 与 new_student_no，实际：${lines[0]}`);
  process.exit(2);
}
const iId = col('student_id');
const iOld = col('old_student_no');
const iNew = col('new_student_no');

const plans = [];
const errors = [];
const seenNew = new Map();
const NO_PATTERN = /^[0-9A-Za-z-]{4,20}$/;

lines.slice(1).forEach((line, idx) => {
  const cells = line.split(',').map(s => s.trim());
  const where = `第 ${idx + 2} 行`;
  const id = cells[iId];
  const oldNo = iOld >= 0 ? (cells[iOld] || '') : '';
  const newNo = cells[iNew];

  if (!/^\d+$/.test(id || '')) return errors.push(`${where}：student_id 非法「${id}」`);
  if (!seedRows.has(id)) return errors.push(`${where}：种子中不存在 student_id=${id}`);
  if (!newNo) return errors.push(`${where}：student_id=${id} 的 new_student_no 为空`);
  if (!NO_PATTERN.test(newNo)) return errors.push(`${where}：新学号「${newNo}」格式非法（仅字母数字与连字符，4-20 位）`);
  if (!/^\d{13}$/.test(newNo)) {
    console.warn(`[WARN] ${where}：新学号「${newNo}」不是 13 位数字，与现有学号形态不同，请确认`);
  }

  const current = seedRows.get(id);
  if (oldNo && oldNo !== current) {
    return errors.push(`${where}：old_student_no 填的是「${oldNo}」，但种子中 student_id=${id} 当前是「${current}」`);
  }
  if (newNo === current) return; // 已经是目标值，幂等跳过

  if (seenNew.has(newNo)) {
    return errors.push(`${where}：新学号「${newNo}」与第 ${seenNew.get(newNo)} 行重复`);
  }
  seenNew.set(newNo, idx + 2);

  const holders = (seedNoToId.get(newNo) || []).filter(x => x !== id);
  if (holders.length > 0) {
    return errors.push(`${where}：新学号「${newNo}」已被 student_id=${holders.join('/')} 占用（撞号）`);
  }

  plans.push({ id, oldNo: current, newNo });
});

if (errors.length > 0) {
  console.error(`\n[FAIL] 对照表校验未通过，共 ${errors.length} 条问题，未改动任何文件：`);
  errors.forEach(e => console.error(`  - ${e}`));
  process.exit(1);
}
if (plans.length === 0) {
  console.log(`[OK] 无需回填：对照表 ${lines.length - 1} 行全部与种子一致（幂等）`);
  process.exit(0);
}

console.log(`[OK] 校验通过，待回填 ${plans.length} 条：`);
console.log('student_id\t原学号\t\t\t新学号');
plans.forEach(p => console.log(`${p.id}\t\t${p.oldNo}\t${p.newNo}`));

if (!applySeed && !emit) {
  console.log('\n[dry-run] 未改动文件。加 --apply-seed 改种子，加 --emit 生成 Flyway 迁移与回滚。');
  process.exit(0);
}

// ---------- 3. 重写种子 ----------
if (applySeed) {
  const byId = new Map(plans.map(p => [p.id, p]));
  const out = seedRaw.split(/(\r?\n)/).map((chunk, i, arr) => {
    if (i % 2 === 1) return chunk; // 行尾符原样保留
    if (!chunk.includes('`sam_student`')) return chunk;
    const m = chunk.match(seedLine);
    if (!m) return chunk;
    const p = byId.get(m[1]);
    if (!p) return chunk;
    return chunk.replace(`VALUES (${m[1]},'${m[2]}',`, `VALUES (${m[1]},'${p.newNo}',`);
  }).join('');
  fs.writeFileSync(SEED, out, 'utf8');
  console.log(`\n[OK] 已重写种子：${SEED}（${plans.length} 条）`);
}

// ---------- 4. 生成迁移与回滚 ----------
if (emit) {
  const today = new Date();
  const pad = n => String(n).padStart(2, '0');
  const dateTag = `${today.getFullYear()}${pad(today.getMonth() + 1)}${pad(today.getDate())}`;
  // 版本号必须与同日已有迁移（任意描述）错开：Flyway 只认 V<日期>_<序号> 这一段
  const usedSeq = new Set(
    fs.readdirSync(MIGRATION_DIR)
      .map(f => {
        const m = f.match(new RegExp(`^V${dateTag}_(\\d+)__`));
        return m ? Number(m[1]) : null;
      })
      .filter(n => n !== null)
  );
  let seq = 1;
  while (usedSeq.has(seq)) seq += 1;
  const fileName = `V${dateTag}_${seq}__p2_backfill_student_no.sql`;
  const head = `-- P-2 权宜学号回填（由 bin/p2-student-no-backfill.js 生成，共 ${plans.length} 条）\n` +
    `-- 对照表：${path.basename(mapFile)}\n` +
    '-- 幂等：WHERE 同时匹配 student_id 与旧学号，重复执行影响 0 行\n\n';
  const forward = plans.map(p =>
    `UPDATE \`sam_student\` SET \`student_no\` = '${p.newNo}' WHERE \`student_id\` = ${p.id} AND \`student_no\` = '${p.oldNo}';\n`
  ).join('\n');
  const backward = plans.map(p =>
    `UPDATE \`sam_student\` SET \`student_no\` = '${p.oldNo}' WHERE \`student_id\` = ${p.id} AND \`student_no\` = '${p.newNo}';\n`
  ).join('\n');

  fs.writeFileSync(path.join(MIGRATION_DIR, fileName), head + forward, 'utf8');
  fs.writeFileSync(path.join(ROLLBACK_DIR, fileName), `-- 回滚：P-2 学号回填（${plans.length} 条）\n\n` + backward, 'utf8');
  console.log(`[OK] 已生成迁移：${path.join(MIGRATION_DIR, fileName)}`);
  console.log(`[OK] 已生成回滚：${path.join(ROLLBACK_DIR, fileName)}`);
}
