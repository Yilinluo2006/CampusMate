#Requires -Version 7.0
# 仅对独立测试库执行，每次创建三个随机测试用户。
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

$owner = New-TestUser '发起人'
$a = New-TestUser '甲'
$b = New-TestUser '乙'
$aid = (Invoke-Check GET users/me $a).id
$bid = (Invoke-Check GET users/me $b).id
$cat = @(Invoke-Check GET activities/categories $owner)[0].id
$tag = @(Invoke-Check GET users/me/profile/interests $a)[0].id
Invoke-Check PUT users/me/profile/interests $a @{tagIds=@($tag)} | Out-Null
$key = [guid]::NewGuid().ToString('N')
$now = [DateTime]::UtcNow
$draft = @{
    title="约球$key"; categoryId=$cat; description='新手友好'; area='东区'; location='体育馆'
    signupDeadline=$now.AddDays(1).ToString('o'); startsAt=$now.AddDays(2).ToString('o')
    endsAt=$now.AddDays(3).ToString('o'); capacity=1; tagIds=@($tag)
}
Invoke-Check POST activities $owner ($draft + @{joinMode='INVALID'}) 400
$id = Invoke-Check POST activities $owner $draft
$path = "activities/$id"
$list = Invoke-Check GET "activities?keyword=$key&categoryId=$cat&area=东区&page=1&size=1" $a
if ($list.total -ne 1 -or $list.records[0].id -ne $id) { throw '条件搜索错误' }
if ((Invoke-Check GET "activities?keyword=$key&page=2&size=1" $a).records.Count -ne 0) { throw '分页错误' }
Invoke-Check GET 'activities?size=0' $a $null 400
$detail = Invoke-Check GET $path $a
if ($detail.commonTags -ne 1 -or $detail.state -ne 'OPEN' -or $detail.joinMode -ne 'REVIEW') { throw '详情错误' }
$rec = @(Invoke-Check GET activities/recommendations $a)
if (!$rec -or $rec[0].commonTags -lt 1) { throw '兴趣推荐错误' }
Invoke-Check POST "$path/applications" $owner $null 400
Invoke-Check POST "$path/applications" $a | Out-Null
Invoke-Check POST "$path/applications" $a $null 409
Invoke-Check GET "$path/applications" $a $null 403
Invoke-Check PUT "$path/applications/${aid}?accept=true" $b $null 403
Invoke-Check DELETE "$path/applications/me" $a | Out-Null
Invoke-Check POST "$path/applications" $a | Out-Null
Invoke-Check POST "$path/applications" $b | Out-Null
if (@(Invoke-Check GET "$path/applications" $owner).Count -ne 2) { throw '申请列表错误' }
# 同时审批两条申请，最后一个名额只能分配一次。
$codes = @($aid,$bid) | ForEach-Object -Parallel {
    $r = Invoke-WebRequest "$using:root/$using:path/applications/${_}?accept=true" -Method PUT -SkipHttpErrorCheck -Headers @{Authorization="Bearer $using:owner"}
    $r.StatusCode
}
if (($codes | Sort-Object) -join ',' -ne '200,409') { throw "并发审核错误 $codes" }
$detail = Invoke-Check GET $path $a
if ($detail.state -ne 'FULL' -or $detail.joinedCount -ne 1) { throw '名额错误' }
$winner = if ($detail.myStatus -eq 'APPROVED') { $a } else { $b }
$other = if ($winner -eq $a) { $bid } else { $aid }
Invoke-Check DELETE "$path/applications/me" $winner | Out-Null
Invoke-Check DELETE "$path/applications/me" $winner $null 409
if ((Invoke-Check GET $path $a).state -ne 'OPEN') { throw '退出未释放名额' }
Invoke-Check PUT "$path/applications/${other}?accept=false" $owner | Out-Null
$direct = Invoke-Check POST activities $owner ($draft + @{joinMode='DIRECT'})
$apply = "activities/$direct/applications"
if ((Invoke-Check POST $apply $a) -ne 'APPROVED') { throw '直接加入错误' }
Invoke-Check POST $apply $b $null 409
Invoke-Check DELETE "$apply/me" $a | Out-Null
Invoke-Check POST $apply $a | Out-Null
if ((Invoke-Check GET "activities/$direct" $a).joinedCount -ne 1) { throw '重新加入错误' }
Write-Host '通过：分类、发布、搜索、分页、详情、推荐、权限、申请、并发审核、退出和重报'
