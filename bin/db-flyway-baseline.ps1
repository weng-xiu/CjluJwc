# ============================================================
# db-flyway-baseline.ps1 — 从 legacy 重放库生成可重放的 Flyway V1 基线
#
# 背景：db/migration/V1__legacy_baseline.sql 原本只是占位脚本，空库执行
#       FLYWAY_ENABLED=true 时后续迁移会因表不存在而失败。A-8 需要一条
#       「空库 migrate 即可建到当前结构」的单轨路径。
#
# 输入：一个已按 db/legacy/manifest.txt 完整重放过的 MySQL 库（推荐用
#       bin/db-baseline.ps1 在临时实例上生成，禁止直接用生产库）。
#
# ！！A-8 收口后：本脚本只是 V1 基线的「生成器」，产物 V1__legacy_baseline.sql
# ！！已冻结入库。日常迁移一律新增 db/migration 版本，不要重跑本脚本覆盖 V1。
#
# 输出：db/migration/V1__legacy_baseline.sql
#       - 业务/框架表结构（不含 ACT_*/FLW_*）
#       - sql/flowable_create_all.sql 的 Flowable 引擎表（保留大写表名）
#       - 框架参考数据（菜单/字典/角色/配置/打印模板/上报字段/AI 知识库等）
#       - 不包含业务流水、日志、学生/教师个人数据
#
# 用法：
#   powershell -File bin/db-flyway-baseline.ps1 `
#     -DbPort 3308 -DbName yu_legacy_seed -DbPassword 123456 `
#     -MysqlBin "C:\Program Files\MySQL\MySQL Server 8.0\bin"
# ============================================================
param(
    [string]$DbHost  = "127.0.0.1",
    [int]   $DbPort  = 3306,
    [string]$DbUser  = "root",
    [string]$DbPassword = "root",
    [string]$DbName  = "yu-cjlujwc",
    [string]$MysqlBin = "",
    [string]$OutFile = "db\migration\V1__legacy_baseline.sql",
    [string]$Root = (Split-Path -Parent $PSScriptRoot)
)

# mysql 客户端的密码告警走 stderr；PowerShell 5 在 Stop 模式下会把它当终止错误
$ErrorActionPreference = 'Continue'
Set-Location $Root

function Find-MySqlTool([string]$Name) {
    if ($MysqlBin) {
        $candidate = Join-Path $MysqlBin "$Name.exe"
        if (Test-Path $candidate) { return $candidate }
    }
    $cmd = Get-Command $Name -ErrorAction SilentlyContinue
    if ($cmd) { return $cmd.Source }
    foreach ($base in @(
        "C:\Program Files\MySQL\MySQL Server 8.0\bin",
        "C:\Program Files\MySQL\MySQL Server 5.7\bin",
        "D:\websever\mysql\bin")) {
        $candidate = Join-Path $base "$Name.exe"
        if (Test-Path $candidate) { return $candidate }
    }
    throw "未找到 $Name，请用 -MysqlBin 指定 MySQL bin 目录"
}

$mysql = Find-MySqlTool 'mysql'
$mysqldump = Find-MySqlTool 'mysqldump'

$conn = @("--host=$DbHost", "--port=$DbPort", "--user=$DbUser", "--password=$DbPassword")

# ---------- 0. 输入库体检 ----------
$tableCount = & $mysql @conn @("--default-character-set=utf8mb4", "-N", "-e",
    "SELECT COUNT(*) FROM INFORMATION_SCHEMA.TABLES WHERE TABLE_SCHEMA='$DbName' AND TABLE_TYPE='BASE TABLE';") 2>$null
if ($LASTEXITCODE -ne 0) { throw "连接数据库失败：$DbName" }
if ([int]$tableCount -lt 150) {
    throw "输入库 $DbName 只有 $tableCount 张表，疑似未完整执行 legacy 清单；请先用 bin/db-baseline.ps1 重放"
}

$allTables = & $mysql @conn @("--default-character-set=utf8mb4", "-N", "-e",
    "SELECT TABLE_NAME FROM INFORMATION_SCHEMA.TABLES WHERE TABLE_SCHEMA='$DbName' AND TABLE_TYPE='BASE TABLE' ORDER BY TABLE_NAME;") 2>$null
$businessTables = @($allTables | Where-Object {
    $_ -notmatch '^(?i)(act_|flw_)' -and $_ -ne 'db_legacy_baseline_log' -and $_ -ne 'flyway_schema_history'
})
if ($businessTables.Count -lt 50) { throw "业务表数量异常：$($businessTables.Count)" }

# 参考数据白名单：只放框架元数据与功能种子，不放业务流水/个人数据
$refTables = @(
    'sys_ai_knowledge',
    'sys_config',
    'sys_dept',
    'sys_dict_data',
    'sys_dict_type',
    'sys_job',
    'sys_menu',
    'sys_post',
    'sys_print_template',
    'sys_role',
    'sys_role_dept',
    'sys_role_menu',
    'sys_status_report_field',
    'sys_user_role',
    'sys_user_post'
)

Write-Output "[0] 输入库 $DbName：$tableCount 张表，业务表 $($businessTables.Count) 张，参考表 $($refTables.Count) 张"

# ---------- 1. 业务表结构 ----------
Write-Output "[1] 导出业务表结构 ..."
$schemaArgs = $conn + @(
    "--no-data", "--skip-add-drop-table", "--skip-comments", "--skip-set-charset",
    "--compact", "--skip-add-locks", "--skip-disable-keys", "--set-gtid-purged=OFF",
    "--default-character-set=utf8mb4", $DbName
) + $businessTables
$schema = (& $mysqldump @schemaArgs 2>$null) -join "`n"
if (-not $schema -or $schema -notmatch 'CREATE TABLE') { throw "业务表结构导出为空" }

# ---------- 2. Flowable 引擎表结构 ----------
Write-Output "[2] 读取 Flowable 引擎表结构 ..."
$flowablePath = Join-Path $Root 'sql/flowable_create_all.sql'
if (-not (Test-Path $flowablePath)) { throw "缺少 $flowablePath" }
$flowable = [System.IO.File]::ReadAllText($flowablePath)
if ($flowable.Length -gt 0 -and $flowable[0] -eq [char]0xFEFF) { $flowable = $flowable.Substring(1) }
$flowable = $flowable.Trim()

# ---------- 3. 参考数据 ----------
Write-Output "[3] 导出参考数据 ..."
$dataArgs = $conn + @(
    "--no-create-info", "--complete-insert", "--skip-extended-insert", "--skip-add-locks",
    "--skip-comments", "--compact", "--skip-disable-keys", "--set-gtid-purged=OFF",
    "--default-character-set=utf8mb4", $DbName
) + $refTables
$data = (& $mysqldump @dataArgs 2>$null) -join "`n"
if (-not $data -or $data -notmatch 'INSERT INTO') { throw "参考数据导出为空" }
# 框架种子里的演示联系方式统一替换为合成值，避免 PII 门禁命中与真实号码入库
$data = $data -replace '15888888888', '13800000000'
$data = $data -replace '15666666666', '13800000001'
$data = $data -replace 'ry@163\.com', 'admin@example.invalid'
$data = $data -replace 'ry@qq\.com', 'dept@example.invalid'

# sys_user 只保留 admin，且把默认演示联系方式替换为合成值（避免 PII 门禁与真实数据入库）
$userData = (& $mysqldump @($conn + @(
    "--no-create-info", "--complete-insert", "--skip-extended-insert", "--skip-add-locks",
    "--skip-comments", "--compact", "--skip-disable-keys", "--set-gtid-purged=OFF",
    "--default-character-set=utf8mb4", "--where=user_id = 1", $DbName, 'sys_user'
)) 2>$null) -join "`n"
if ($userData -match 'INSERT INTO') {
    $userData = $userData -replace '15888888888', '13800000000'
    $userData = $userData -replace 'ry@163\.com', 'admin@example.invalid'
    $data = $data + "`n" + $userData
} else {
    throw "未能导出 admin 用户种子（sys_user.user_id=1）"
}

# ---------- 4. 规范化 ----------
function Normalize-Sql([string]$text) {
    $text = $text -replace "`r`n", "`n"
    # 去掉自增值，避免不同环境导出结果漂移
    $text = [regex]::Replace($text, 'AUTO_INCREMENT=\d+\s*', '')
    # 容忍 V1 被误执行：只建缺失表，不 DROP 现有表
    $text = [regex]::Replace($text, 'CREATE TABLE `', 'CREATE TABLE IF NOT EXISTS `')
    # 清理 mysqldump 的会话包装
    $text = [regex]::Replace($text, '(?m)^LOCK TABLES .*$', '')
    $text = [regex]::Replace($text, '(?m)^UNLOCK TABLES;.*$', '')
    $text = [regex]::Replace($text, '(?m)^/\*!40000 ALTER TABLE .*$', '')
    return $text.Trim()
}

$schema = Normalize-Sql $schema
$flowable = Normalize-Sql $flowable
$data = Normalize-Sql $data

$header = @"
-- =====================================================================================
-- 版本：V1
-- 标题：legacy baseline（真实结构与参考数据）
-- 目的：把 sql/ 下 0.01–0.71 历史脚本的最终结构固化为可重放基线，使空库执行
--       Flyway migrate 即可得到可启动、可跑集成测试的数据库。
-- 来源：bin/db-baseline.ps1 在干净 MySQL 上按 db/legacy/manifest.txt 重放后的库
--       （禁止直接使用生产库生成）。
-- 包含：业务/框架表结构、Flowable 引擎表（大写表名）、框架参考数据。
-- 不包含：业务流水、登录/操作日志、学生/教师个人数据；admin 联系方式已替换为合成值。
-- 生成：bin/db-flyway-baseline.ps1（修改历史脚本后重新生成，不要手改本文件）
-- 回滚：db/rollback/V1__legacy_baseline.sql（IRREVERSIBLE，需从升级前备份恢复）
-- =====================================================================================

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- -------------------------------------------------------------------------------------
-- 一、业务与框架表结构
-- -------------------------------------------------------------------------------------

"@

$footer = @"

-- -------------------------------------------------------------------------------------
-- 四、收尾
-- -------------------------------------------------------------------------------------

SET FOREIGN_KEY_CHECKS = 1;
"@

$content = $header + $schema + "`n`n-- -------------------------------------------------------------------------------------`n-- 二、Flowable 引擎表结构（来源 sql/flowable_create_all.sql）`n-- -------------------------------------------------------------------------------------`n`n" + $flowable + "`n`n-- -------------------------------------------------------------------------------------`n-- 三、框架参考数据（白名单）`n-- -------------------------------------------------------------------------------------`n`n" + $data + $footer

$outPath = Join-Path $Root $OutFile
$outDir = Split-Path -Parent $outPath
if (-not (Test-Path $outDir)) { New-Item -ItemType Directory -Path $outDir | Out-Null }
[System.IO.File]::WriteAllText($outPath, $content, (New-Object System.Text.UTF8Encoding($false)))

$lines = ($content -split "`n").Count
$size = (Get-Item $outPath).Length
Write-Output "[4] 已生成 $OutFile：$lines 行 / $size 字节"
Write-Output "    业务表 $($businessTables.Count) 张；参考数据 $($refTables.Count + 1) 张（含 admin 用户）"

# ---------- 5. 刷新 legacy 冻结清单（A-8） ----------
# 哈希按 LF 归一化，Windows(CRLF) 与 Linux(CI/LF) 检出结果一致
function Get-NormalizedSha256([string]$Path) {
    $text = [System.IO.File]::ReadAllText($Path)
    $text = $text -replace "`r`n", "`n"
    $bytes = (New-Object System.Text.UTF8Encoding($false)).GetBytes($text)
    $sha = [System.Security.Cryptography.SHA256]::Create()
    try {
        return ([System.BitConverter]::ToString($sha.ComputeHash($bytes))).Replace('-', '').ToLower()
    } finally {
        $sha.Dispose()
    }
}

$sqlDir = Join-Path $Root 'sql'
$lockMap = [ordered]@{}
Get-ChildItem $sqlDir -Recurse -Filter '*.sql' -File |
    Where-Object { $_.FullName -notmatch '\\sql\\备份\\' } |
    ForEach-Object {
        $rel = ($_.FullName.Substring($Root.Length + 1) -replace '\\', '/')
        $lockMap[$rel] = Get-NormalizedSha256 $_.FullName
    }
foreach ($rel in @('db/legacy/manifest.txt', 'db/legacy/MANIFEST.md')) {
    $lockMap[$rel] = Get-NormalizedSha256 (Join-Path $Root $rel)
}
$lockObj = [ordered]@{
    version = 1
    description = 'A-8 legacy 冻结清单：修改任何历史脚本或清单必须重新生成 V1 并显式更新本文件（哈希按 LF 归一化，跨平台一致）'
    files = $lockMap
}
$lockPath = Join-Path $Root 'db/legacy/lock.json'
[System.IO.File]::WriteAllText($lockPath, ($lockObj | ConvertTo-Json -Depth 4), (New-Object System.Text.UTF8Encoding($false)))
Write-Output "[5] 已刷新 db/legacy/lock.json：$($lockMap.Count) 个文件"

Write-Output "下一步：在空库执行 Flyway migrate，并跑 bin/schema-index-check.js 与集成测试验证"
