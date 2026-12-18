#Requires -Version 7.0
# 仅在独立测试库运行。保留一个普通账号和一条活动用于复查。
param([int]$Port = 8080, [string]$AdminToken)
$ErrorActionPreference = 'Stop'
$root = "http://127.0.0.1:$Port/api"
if (!$AdminToken) { $AdminToken = Read-Host '输入测试管理员的 JWT（不含 Bearer）' -MaskInput }

function Invoke-Check($method, $path, $token, $body = $null, $expected = 200) {
    $headers = @{}
    if ($token) { $headers.Authorization = "Bearer $token" }
    $json = if ($body) { ConvertTo-Json -InputObject $body -Depth 5 }
    $r = Invoke-WebRequest "$root/$path" -Method $method -Body $json -Headers $headers -SkipHttpErrorCheck -ContentType 'application/json; charset=utf-8'
    if ($r.StatusCode -ne $expected) { throw "$method $path 期望 $expected，实际 $($r.StatusCode)" }
    return ($r.Content | ConvertFrom-Json).data
}

function New-TestUser($nickname) {
    $account = @{username = 'test_' + [guid]::NewGuid().ToString('N').Substring(0,12); password = [guid]::NewGuid().ToString('N')}
    Invoke-Check POST auth/register $null ($account + @{nickname=$nickname}) | Out-Null
    return (Invoke-Check POST auth/login $null $account).token
}


$me = Invoke-Check GET users/me $AdminToken
if ($me.role -ne 'ADMIN') { throw '需要测试管理员账号' }
$stats = Invoke-Check GET admin/stats $AdminToken
$user = New-TestUser '测试队员'
$account = Invoke-Check GET users/me $user
$uid = $account.id
$now = [DateTime]::UtcNow
$id = Invoke-Check POST activities $user @{
    title = "自习组队 $uid"; description = '两小时专注学习'; area = '北区'; location = '图书馆'
    categoryId = @(Invoke-Check GET activities/categories $user)[0].id
    signupDeadline = $now.AddDays(1); startsAt = $now.AddDays(2); endsAt = $now.AddDays(3); capacity = 2
}

Invoke-Check GET admin/stats $null $null 401
foreach ($path in 'admin/stats','admin/activities','admin/users') {
    Invoke-Check GET $path $user $null 403
}
$enable = "admin/users/$uid/enabled?enabled="
$visible = "admin/activities/$id/visible?visible="
Invoke-Check PUT ($enable+'false') $user $null 403
Invoke-Check PUT ($visible+'false') $user $null 403
Invoke-Check PUT "admin/users/$($me.id)/enabled?enabled=false" $AdminToken $null 404
$list = Invoke-Check GET "admin/users?keyword=$($account.username)" $AdminToken
if ($list.total -ne 1 -or $list.records[0].id -ne $uid) { throw '用户查询失败' }

Invoke-Check PUT ($enable+'false') $AdminToken
try {
    Invoke-Check GET users/me $user $null 401
    if ((Invoke-Check GET admin/stats $AdminToken).disabled -ne ($stats.disabled+1)) { throw '禁用数量错误' }
} finally {
    Invoke-Check PUT ($enable+'true') $AdminToken
}
Invoke-Check GET users/me $user | Out-Null

Invoke-Check PUT ($visible+'false') $AdminToken
try {
    Invoke-Check GET "activities/$id" $user $null 404
    if ((Invoke-Check GET admin/stats $AdminToken).removed -ne ($stats.removed+1)) { throw '下架数量错误' }
} finally {
    Invoke-Check PUT ($visible+'true') $AdminToken
}
Invoke-Check GET "activities/$id" $user | Out-Null
Write-Host '通过：管理权限、账号查询与禁用、活动下架与恢复、统计更新'
