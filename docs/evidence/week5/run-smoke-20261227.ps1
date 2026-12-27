# 第 2 次 AI Skill 使用：按 docs/ai-skill/repair-api-smoke.md 执行 10 条请求
$ErrorActionPreference = 'Stop'
$base = 'http://localhost:8080'
$log = 'D:\AAA肥鱼供货商\后端项目\_tmp\week5\campus-repair\docs\evidence\smoke-8-api-20261227.log'
$lines = [System.Collections.Generic.List[string]]::new()
$lines.Add('校园报修 8 接口冒烟自测（repair-api-smoke，第 2 次真实使用）')
$lines.Add("执行时间：$(Get-Date -Format 'yyyy-MM-dd HH:mm:ss zzz')")
$lines.Add("服务：$base")
$lines.Add('前置：演示库初始数据 分类 5 / 工单 6 / 记录 3')
$lines.Add('')

$script:results = @()
$script:allPass = $true

function Invoke-Case {
    param([int]$n, [string]$label, [string]$method, [string]$url, [string]$body,
          [int]$expectCode, [string]$expectContains, [scriptblock]$extra)

    $h = @{ Uri = ($base + $url); Method = $method; UseBasicParsing = $true; SkipHttpErrorCheck = $true; TimeoutSec = 15 }
    if ($null -ne $body) { $h['Body'] = $body; $h['ContentType'] = 'application/json; charset=utf-8' }
    $r = Invoke-WebRequest @h
    $raw = $r.Content
    $j = $raw | ConvertFrom-Json
    $problems = @()
    if ($j.code -ne $expectCode) { $problems += "code 期望 $expectCode，实际 $($j.code)" }
    if ($expectContains -and ($j.message -notlike "*$expectContains*")) {
        $problems += "message 未包含「$expectContains」，实际「$($j.message)」"
    }
    if ($extra) {
        try {
            $extraMsg = & $extra $j
            if ($extraMsg) { $problems += $extraMsg }
        } catch {
            $problems += "附加断言异常：$($_.Exception.Message)"
        }
    }
    $pass = ($problems.Count -eq 0)
    if (-not $pass) { $script:allPass = $false }
    $msg = [string]$j.message
    $script:results += [pscustomobject]@{
        n = $n; label = $label; expectCode = $expectCode; actualCode = [int]$j.code
        message = $msg; pass = $pass; problems = ($problems -join '；')
    }
    $lines.Add("[#${n}] $label")
    $lines.Add("  $method $url")
    if ($null -ne $body) { $lines.Add("  body: $body") }
    $lines.Add("  HTTP=$($r.StatusCode) code=$($j.code) message=$msg")
    $lines.Add("  raw: $raw")
    $lines.Add("  结果：" + $(if ($pass) { 'PASS' } else { 'FAIL：' + ($problems -join '；') }))
    $lines.Add('')
}

$check5 = { param($j) if ($j.data.total -ne 5) { return "data.total 期望 5，实际 $($j.data.total)" } }
$check6 = { param($j) if ($j.data.total -ne 6) { return "data.total 期望 6，实际 $($j.data.total)" } }
$checkDetail = { param($j)
    if ($j.data.categoryName -ne '网络故障') { return "categoryName 期望 网络故障，实际 $($j.data.categoryName)" }
    if ($j.data.records.Count -ne 2) { return "records 期望 2 条，实际 $($j.data.records.Count)" }
}

Invoke-Case 1 '分类分页查询' 'GET' '/api/categories?page=1&size=10' $null 200 '' $check5
Invoke-Case 2 '新增分类：空名称' 'POST' '/api/categories' '{"name":""}' 400 '分类名称不能为空' $null
Invoke-Case 3 '修改分类：不存在' 'PUT' '/api/categories/9999' '{"name":"不存在分类"}' 404 '分类不存在：9999' $null
Invoke-Case 4 '报修单分页查询' 'GET' '/api/repairs?page=1&size=10' $null 200 '' $check6
Invoke-Case 5 '新增报修单：缺报修人姓名' 'POST' '/api/repairs' '{"reporterPhone":"13800000000","categoryId":1,"location":"测试地点"}' 400 '报修人姓名不能为空' $null
Invoke-Case 6 '报修单详情' 'GET' '/api/repairs/2' $null 200 '' $checkDetail
Invoke-Case 7 '状态流转：DONE→PENDING 非法' 'PATCH' '/api/repairs/3/status' '{"status":"PENDING"}' 400 '不允许从 DONE 变更为 PENDING' $null
Invoke-Case 8 '新增处理记录：缺处理说明' 'POST' '/api/repairs/2/records' '{"handlerName":"测试员","content":"","status":"DONE"}' 400 '处理说明不能为空' $null
Invoke-Case 9 '修改分类：空请求体' 'PUT' '/api/categories/9999' '' 400 '请求体格式错误' $null
Invoke-Case 10 '状态流转：非法状态值' 'PATCH' '/api/repairs/3/status' '{"status":"XXX"}' 400 '状态参数不合法' $null

$cat = Invoke-RestMethod -Uri "$base/api/categories?page=1&size=10" -TimeoutSec 15
$rep = Invoke-RestMethod -Uri "$base/api/repairs?page=1&size=10" -TimeoutSec 15
$catTotal = [int]$cat.data.total
$repTotal = [int]$rep.data.total
$dataOk = ($catTotal -eq 5 -and $repTotal -eq 6)
if (-not $dataOk) { $script:allPass = $false }
$passCount = @($script:results | Where-Object pass).Count

$lines.Add('--- 结果汇总 ---')
foreach ($r in $script:results) {
    $lines.Add(("{0} | {1} | 期望 {2} | 实际 {3} | {4} | {5}" -f $r.n, $r.label, $r.expectCode, $r.actualCode, ($r.message -replace "`r?`n", ' '), $(if ($r.pass) { '通过' } else { '失败' })))
}
$lines.Add('')
$lines.Add("跑完复查：categories_total=$catTotal repairs_total=$repTotal（期望 5 / 6）")
$lines.Add("结论：" + $(if ($script:allPass) { "PASS（$passCount/10）" } else { "FAIL（通过 $passCount/10，见上）" }))
$lines.Add("原始输出归档：docs/evidence/smoke-8-api-20261227.log")

Set-Content -Path $log -Value $lines -Encoding UTF8
$lines | ForEach-Object { Write-Host $_ }
if (-not $script:allPass) { exit 1 }
