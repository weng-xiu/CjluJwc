# ============================================================
# db-manifest-check.ps1 — 数据库脚本清单一致性校验（无网络、无 DB，适合 CI）
# 适用：本地提交前自查 / CI 门禁
# 用法：
#   powershell -File bin/db-manifest-check.ps1
#   powershell -File bin/db-manifest-check.ps1 -Quiet   # 只输出结论
# 校验项：
#   1) db/legacy/manifest.txt 语法与序号唯一性
#   2) 清单登记的脚本文件确实存在
#   3) sql/ 下所有 .sql 均已登记（防止新增脚本逃逸基线管理）
#   4) 清单中不存在指向已消失文件的条目
#   5) db/migration 与 db/rollback 成对（每个变更都有回滚脚本）
#   6) db/migration 文件名符合 Flyway V 命名规范，且版本号不重复
# 退出码：0=全部通过，1=存在 FAIL
# ============================================================
param(
    [string]$Root = (Split-Path -Parent $PSScriptRoot),
    [switch]$Quiet,
    [switch]$SelfTest,
    [switch]$AllowUntrackedCiAssets,
    [string]$ExpandSql
)

$ErrorActionPreference = 'Continue'
$fail = 0
$warn = 0

function Write-Line($msg) { if (-not $Quiet) { Write-Output $msg } }
function Fail($msg) { $script:fail++; Write-Output "[FAIL] $msg" }
function Warn($msg) { $script:warn++; Write-Output "[WARN] $msg" }
function Ok($msg)   { Write-Line "[ OK ] $msg" }

# A-8：legacy 冻结哈希按 LF 归一化，避免 Windows(CRLF) 与 Linux(CI/LF) 检出差异导致误报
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

# CI 只使用仓库相对、独占一行的 SOURCE；展开后交给 mysql --batch，首个 SQL 错误即失败。
function Get-SqlBatch([string]$Rel, [scriptblock]$ReadAsset, [string[]]$Stack = @()) {
    $Rel = $Rel -replace '\\', '/' -replace '^\./', ''
    if ($Rel -cnotmatch '^(db|sql|testdata)/[\w./-]+\.sql$' -or $Rel -match '(^|/)\.\.?(/|$)') {
        throw "不支持的 SQL 路径：$Rel"
    }
    if ($Stack -ccontains $Rel) { throw "SOURCE 循环：$(($Stack + $Rel) -join ' -> ')" }
    $text = & $ReadAsset $Rel
    $lines = foreach ($line in ($text -split '\r?\n')) {
        if ($line -match '^\s*(?:SOURCE\b|\\\.)\s*(.*)$') {
            $target = ($Matches[1] -replace '\s*;\s*(?:--.*)?$', '').Trim().Trim('"', "'")
            Get-SqlBatch -Rel $target -ReadAsset $ReadAsset -Stack ($Stack + $Rel)
        } else {
            $line
        }
    }
    return ($lines -join "`n")
}

# 仅检查 ci.yml 中显式的 bin 脚本、SQL 路径及递归 SOURCE，不冒充通用 YAML/Shell 解析器。
function Test-CiAssets([string]$Workflow, [scriptblock]$ReadAsset, [string[]]$Versioned) {
    $assets = [System.Collections.Generic.HashSet[string]]::new([StringComparer]::Ordinal)
    $versionedSet = [System.Collections.Generic.HashSet[string]]::new([StringComparer]::Ordinal)
    foreach ($rel in $Versioned) { [void]$versionedSet.Add($rel) }
    $errors = [System.Collections.Generic.List[string]]::new()
    $originalReader = $ReadAsset
    $reader = {
        param($rel)
        if ($assets.Add($rel) -and -not $versionedSet.Contains($rel)) {
            $errors.Add("CI 资产未纳入版本控制：$rel")
        }
        & $originalReader $rel
    }.GetNewClosure()
    $active = $Workflow -replace '(?m)^\s*#.*$', ''
    $pattern = '(?<![\w/])(?:\./)?(?:bin/[\w./-]+\.(?:ps1|js)|(?:db|sql|testdata)/[\w./-]+\.sql)(?![\w./-])'
    $refs = @([regex]::Matches($active, $pattern) | ForEach-Object { $_.Value -replace '^\./', '' } | Sort-Object -Unique)
    if ($refs.Count -eq 0) { $errors.Add('CI 工作流未发现任何受检资产，拒绝空跑') }
    foreach ($rel in $refs) {
        try {
            if ($rel.EndsWith('.sql')) {
                $null = Get-SqlBatch -Rel $rel -ReadAsset $reader
            } else {
                $null = & $reader $rel
            }
        } catch {
            $errors.Add("CI 资产不可用：$rel；$($_.Exception.Message)")
        }
    }
    return [pscustomobject]@{ Assets = @($assets); Errors = @($errors.ToArray()) }
}

if ($SelfTest) {
    $fixture = [System.Collections.Generic.Dictionary[string,string]]::new([StringComparer]::Ordinal)
    $fixture['bin/check.js'] = '// 合成门禁'
    $fixture['testdata/root.sql'] = "SELECT 1;`nSOURCE testdata/child.sql;`nSELECT 4;"
    $fixture['testdata/child.sql'] = "SELECT 2;`nsource sql/leaf.sql;"
    $fixture['sql/leaf.sql'] = 'SELECT 3;'
    $workflow = "run: node bin/check.js`nrun: mysql -e 'source testdata/root.sql'"
    $readFixture = {
        param($rel)
        if (-not $fixture.ContainsKey($rel)) { throw "文件不存在：$rel" }
        return $fixture[$rel]
    }
    function Assert-Ci($condition, $message) { if (-not $condition) { throw $message } }
    $cases = @(
        @{ Name = '完整依赖闭包'; Run = {
            $r = Test-CiAssets $workflow $readFixture @($fixture.Keys)
            Assert-Ci ($r.Errors.Count -eq 0 -and $r.Assets.Count -eq 4) '未遍历全部依赖'
        } },
        @{ Name = '直接资产缺失'; Run = {
            $r = Test-CiAssets 'run: node bin/missing.js' $readFixture @('bin/missing.js')
            Assert-Ci ($r.Errors -match '文件不存在') '未拦截缺失脚本'
        } },
        @{ Name = '递归资产缺失'; Run = {
            $reader = { param($rel); if ($rel -eq 'sql/leaf.sql') { throw '文件不存在' }; & $readFixture $rel }
            $r = Test-CiAssets $workflow $reader @($fixture.Keys)
            Assert-Ci ($r.Errors -match '文件不存在') '未拦截递归缺失'
        } },
        @{ Name = '本地存在但未跟踪'; Run = {
            $r = Test-CiAssets $workflow $readFixture @('bin/check.js', 'testdata/root.sql', 'testdata/child.sql')
            Assert-Ci ($r.Errors.Count -eq 1 -and $r.Errors[0] -match 'sql/leaf.sql') '未拦截未跟踪依赖'
        } },
        @{ Name = '大小写与 Linux 一致'; Run = {
            $r = Test-CiAssets $workflow $readFixture @('bin/check.js', 'testdata/root.sql', 'testdata/child.sql', 'sql/Leaf.sql')
            Assert-Ci ($r.Errors -match '未纳入版本控制') '路径大小写被错误忽略'
        } },
        @{ Name = 'SOURCE 循环'; Run = {
            $r = Test-CiAssets 'run: mysql < testdata/root.sql' { param($rel); 'SOURCE testdata/root.sql;' } @('testdata/root.sql')
            Assert-Ci ($r.Errors -match 'SOURCE 循环') '未拦截循环'
        } },
        @{ Name = 'SOURCE 越界'; Run = {
            $r = Test-CiAssets 'run: mysql < testdata/root.sql' { param($rel); 'SOURCE ../private.sql;' } @('testdata/root.sql')
            Assert-Ci ($r.Errors -match '不支持的 SQL 路径') '未拦截仓库外路径'
        } },
        @{ Name = '注释不算依赖'; Run = {
            $r = Test-CiAssets "# node bin/missing.js`nrun: node bin/check.js" $readFixture @('bin/check.js')
            $sql = Get-SqlBatch 'testdata/root.sql' { param($rel); '-- SOURCE testdata/missing.sql;' }
            Assert-Ci ($r.Errors.Count -eq 0 -and $sql -like '-- SOURCE*') '错误展开注释'
        } },
        @{ Name = '空扫描拒绝'; Run = {
            $r = Test-CiAssets '' $readFixture @($fixture.Keys)
            Assert-Ci ($r.Errors -match '拒绝空跑') '空扫描错误放行'
        } },
        @{ Name = '展开保留顺序且无 SOURCE'; Run = {
            $sql = Get-SqlBatch 'testdata/root.sql' $readFixture
            Assert-Ci ($sql -ceq "SELECT 1;`nSELECT 2;`nSELECT 3;`nSELECT 4;") '展开丢失内容或顺序漂移'
            $quoted = Get-SqlBatch './testdata/root.sql' { param($rel); if ($rel -eq 'testdata/root.sql') { 'SOURCE "./sql/leaf.sql"; -- 注释' } else { 'SELECT 3;' } }
            Assert-Ci ($quoted -ceq 'SELECT 3;') '带引号相对路径展开失败'
        } }
    )
    foreach ($case in $cases) {
        try { & $case.Run; Ok $case.Name } catch { Fail "$($case.Name)：$($_.Exception.Message)" }
    }
    Write-Output "CI 资产自测：$($cases.Count) 项，失败 $fail"
    if ($fail -gt 0) { exit 1 }
    exit 0
}

$readDisk = {
    param($rel)
    Get-Content -LiteralPath (Join-Path $Root $rel) -Raw -Encoding UTF8 -ErrorAction Stop
}
if ($ExpandSql) {
    try {
        $sql = Get-SqlBatch -Rel $ExpandSql -ReadAsset $readDisk
        [Console]::OutputEncoding = [System.Text.UTF8Encoding]::new($false)
        [Console]::Out.WriteLine($sql)
        exit 0
    } catch {
        [Console]::Error.WriteLine($_.Exception.Message)
        exit 1
    }
}

Write-Line "=== db-manifest-check：仓库根 $Root ==="

# ---------- 0) CI 交付资产闭包 ----------
try {
    $gitArgs = @('-c', 'core.quotepath=false', '-C', $Root, 'ls-files', '--cached')
    if ($AllowUntrackedCiAssets) {
        if ($env:CI -eq 'true') { throw 'CI 不允许放宽未跟踪资产检查' }
        $gitArgs += @('--others', '--exclude-standard')
        Warn '本地预检允许尚未跟踪但未被忽略的资产；交付前仍须纳入版本控制'
    }
    $versioned = @(& git @gitArgs)
    if ($LASTEXITCODE -ne 0) { throw 'git ls-files 执行失败' }
    $workflow = & $readDisk '.github/workflows/ci.yml'
    $result = Test-CiAssets $workflow $readDisk $versioned
    foreach ($issue in $result.Errors) { Fail $issue }
    Ok "CI 显式脚本与 SQL SOURCE 依赖检查完成：$($result.Assets.Count) 个资产"
} catch {
    Fail "CI 资产检查无法完成：$($_.Exception.Message)"
}

# ---------- 1) 解析清单 ----------
$manifestPath = Join-Path $Root 'db/legacy/manifest.txt'
if (-not (Test-Path $manifestPath)) {
    Fail "清单不存在：$manifestPath"
    exit 1
}

$entries = @()
$lineNo = 0
foreach ($raw in Get-Content $manifestPath -Encoding UTF8) {
    $lineNo++
    $line = $raw.Trim()
    if ($line -eq '' -or $line.StartsWith('#')) { continue }
    $parts = $line -split '\|'
    if ($parts.Count -lt 3) { Fail "清单第 $lineNo 行字段不足 3 段：$line"; continue }
    $order = $parts[0].Trim()
    $rel   = ($parts[1].Trim() -replace '\\', '/')
    $exec  = $parts[2].Trim().ToUpper()
    if ($order -notmatch '^\d+\.\d{2}$') { Fail "清单第 $lineNo 行序号格式应为 n.nn：$order"; continue }
    if ($exec -notin @('Y', 'N')) { Fail "清单第 $lineNo 行 execute 只能是 Y/N：$exec"; continue }
    $entries += [pscustomobject]@{ LineNo = $lineNo; Order = $order; Path = $rel; Exec = $exec }
}
Ok "清单解析出 $($entries.Count) 条（执行 Y：$(@($entries | Where-Object Exec -eq 'Y').Count)，排除 N：$(@($entries | Where-Object Exec -eq 'N').Count)）"

# 序号唯一 + 递增
$dupOrder = $entries | Group-Object Order | Where-Object Count -gt 1
foreach ($g in $dupOrder) { Fail "序号重复：$($g.Name)（$($g.Group.LineNo -join ', ')）" }
$sorted = @($entries | ForEach-Object { [version]$_.Order })
for ($i = 1; $i -lt $sorted.Count; $i++) {
    if ($sorted[$i] -lt $sorted[$i - 1]) { Fail "清单序号非单调递增，第 $($entries[$i].LineNo) 行：$($entries[$i].Order)"; break }
}
# Y 段（基线 0.xx）内部必须严格递增，N 段（9.xx 排除项）不参与执行
$yOrders = @($entries | Where-Object Exec -eq 'Y' | ForEach-Object { [version]$_.Order })
for ($i = 1; $i -lt $yOrders.Count; $i++) {
    if ($yOrders[$i] -le $yOrders[$i - 1]) { Fail "执行序列内部序号重复或乱序：$($entries[$i].Order)"; break }
}
Ok "序号唯一性与递增性检查完成"

# ---------- 2) 登记的文件必须存在 ----------
foreach ($e in $entries) {
    $full = Join-Path $Root $e.Path
    if (-not (Test-Path $full)) { Fail "清单登记的文件不存在：$($e.Path)（第 $($e.LineNo) 行）" }
}
Ok "登记文件存在性检查完成"

# ---------- 3) sql/ 下不得有未登记脚本 ----------
# sql/备份/ 含真实数据 dump，已被 .gitignore 排除，不参与校验
$sqlDir = Join-Path $Root 'sql'
$registered = @($entries | ForEach-Object { $_.Path })
if (Test-Path $sqlDir) {
    $actual = Get-ChildItem $sqlDir -Recurse -Filter '*.sql' -File | ForEach-Object {
        ($_.FullName.Substring($Root.Length) -replace '\\', '/').TrimStart('/')
    } | Where-Object { $_ -notmatch '^sql/备份/' }
    $missing = @($actual | Where-Object { $registered -notcontains $_ })
    foreach ($m in $missing) { Fail "未登记进基线清单：$m（请在 db/legacy/manifest.txt 补行，说明顺序与是否执行）" }
    Ok "sql/ 实际 .sql 文件 $($actual.Count) 个，未登记 $($missing.Count) 个"
} else {
    Warn "sql/ 目录不存在，跳过未登记检查"
}

# ---------- 5) 回滚成对 ----------
$migDir = Join-Path $Root 'db/migration'
$rbDir  = Join-Path $Root 'db/rollback'
$mig = @()
if (Test-Path $migDir) { $mig = Get-ChildItem $migDir -Filter '*.sql' -File }
$rbNames = @()
if (Test-Path $rbDir) { $rbNames = @(Get-ChildItem $rbDir -Filter '*.sql' -File | ForEach-Object { $_.Name }) }
foreach ($f in $mig) {
    if ($rbNames -notcontains $f.Name) { Fail "变更脚本缺少同名回滚：db/migration/$($f.Name) → 应在 db/rollback/$($f.Name)" }
}
$migNames = @($mig | ForEach-Object { $_.Name })
foreach ($n in $rbNames) {
    if ($migNames -notcontains $n) { Fail "回滚脚本没有对应的变更脚本：db/rollback/$n" }
}
Ok "变更/回滚配对：$($mig.Count) 个变更，$($rbNames.Count) 个回滚"

# ---------- 6) Flyway 命名与版本唯一 ----------
$versions = @()
foreach ($f in $mig) {
    # V<版本>__<描述>.sql，版本内可含点/下划线分段
    if ($f.Name -notmatch '^V(.+)__[A-Za-z0-9_\-]+\.sql$') {
        Fail "命名不符 Flyway 规范（应为 V<版本>__<描述>.sql）：db/migration/$($f.Name)"
        continue
    }
    $v = $Matches[1]
    if ($versions -contains $v) { Fail "Flyway 版本号重复：$v" }
    $versions += $v
}
Ok "Flyway 命名与版本号唯一性检查完成"

# ---------- 7) legacy 冻结（A-8） ----------
$lockPath = Join-Path $Root 'db/legacy/lock.json'
if (-not (Test-Path $lockPath)) {
    Fail "缺少 legacy 冻结清单：db/legacy/lock.json（A-8 起 sql/ 只读）"
} else {
    try {
        $lock = Get-Content $lockPath -Raw -Encoding UTF8 | ConvertFrom-Json
        $locked = @{}
        foreach ($prop in $lock.files.PSObject.Properties) { $locked[$prop.Name] = [string]$prop.Value }
        foreach ($rel in $locked.Keys) {
            $full = Join-Path $Root $rel
            if (-not (Test-Path $full)) { Fail "冻结文件缺失：$rel"; continue }
            $sha = Get-NormalizedSha256 $full
            if ($sha -ne $locked[$rel]) {
                Fail "legacy 文件被修改：$rel（A-8 起 sql/ 冻结；请改为新增 db/migration 迁移并重新生成 V1）"
            }
        }
        if (Test-Path $sqlDir) {
            $actual = Get-ChildItem $sqlDir -Recurse -Filter '*.sql' -File | ForEach-Object {
                ($_.FullName.Substring($Root.Length) -replace '\\', '/').TrimStart('/')
            } | Where-Object { $_ -notmatch '^sql/备份/' }
            foreach ($rel in $actual) {
                if (-not $locked.ContainsKey($rel)) {
                    Fail "sql/ 新增文件未纳入冻结：$rel（新变更请写 db/migration/，并同步 db/legacy/lock.json）"
                }
            }
        }
        Ok "legacy 冻结检查完成：$($locked.Count) 个文件"
    } catch {
        Fail "legacy 冻结检查无法完成：$($_.Exception.Message)"
    }
}

Write-Line ""
if ($fail -gt 0) {
    Write-Output "结果：FAIL（$fail 项失败，$warn 项警告）"
    exit 1
}
Write-Output "结果：PASS（$warn 项警告）"
exit 0
