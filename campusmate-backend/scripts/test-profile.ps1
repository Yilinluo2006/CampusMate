#Requires -Version 7.0
# 仅对独立测试库执行，每次创建两个随机测试用户。
param([int]$Port = 8080)
$ErrorActionPreference = 'Stop'
$root = "http://127.0.0.1:$Port/api"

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

$a = New-TestUser '甲'
$b = New-TestUser '乙'
$p = 'users/me/profile'
Invoke-Check GET $p $null $null 401
Invoke-Check PUT $p $a @{nickname=' '; bio='invalid'} 400
Invoke-Check PUT $p $a @{nickname='小林'; bio='喜欢运动'; preferredArea='东区'} | Out-Null
$profile = Invoke-Check GET $p $a
if ($profile.nickname -ne '小林' -or $profile.preferredArea -ne '东区' -or (Invoke-Check GET $p $b).nickname -ne '乙') { throw '个人资料不一致' }

$tags = Invoke-Check GET "$p/interests" $a
if (!$tags) { throw '请先导入 sql/data.sql' }
$id = $tags[0].id
Invoke-Check PUT "$p/interests" $a @{tagIds=@($id,$id)} | Out-Null
Invoke-Check PUT "$p/interests" $a @{tagIds=@(-1)} 400
$chosen = @(Invoke-Check GET "$p/interests" $a | Where-Object chosen)
if ($chosen.Count -ne 1 -or $chosen[0].id -ne $id) { throw '兴趣保存失败' }
if (Invoke-Check GET "$p/interests" $b | Where-Object chosen) { throw '兴趣未隔离' }

$slot = @{dayOfWeek=6; startMinute=840; endMinute=960}
Invoke-Check PUT "$p/availability" $a @{slots=@($slot)} | Out-Null
Invoke-Check PUT "$p/availability" $a @{slots=@($slot,$slot)} 400
Invoke-Check PUT "$p/availability" $a @{slots=@(@{dayOfWeek=8; startMinute=0; endMinute=30})} 400
if ((Invoke-Check GET "$p/availability" $a).startMinute -ne 840) { throw '空闲时段保存失败' }
if (Invoke-Check GET "$p/availability" $b) { throw '空闲时段未隔离' }
Invoke-Check PUT "$p/availability" $a @{slots=@()} | Out-Null
Invoke-Check PUT "$p/interests" $a @{tagIds=@()} | Out-Null
if (Invoke-Check GET "$p/availability" $a) { throw '时段未清空' }
if (Invoke-Check GET "$p/interests" $a | Where-Object chosen) { throw '兴趣未清空' }
Write-Host '通过：个人资料、兴趣、每周时段、登录校验与用户隔离'
