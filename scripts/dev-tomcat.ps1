<#
  개발 확인용 Tomcat 실행 스크립트.

  설치된 Tomcat(C:\apache-tomcat-11.0.27)의 설정은 건드리지 않는다.
  프로젝트 안 .dev-tomcat 폴더를 CATALINA_BASE로 써서 target\library-finder.war를 띄운다.

  환경변수(D4L_AUTH_KEY, DB_URL, DB_USER, DB_PASSWORD, 선택 D4L_BASE_URL):
    이 창에 있으면 그 값을, 없으면 Windows 사용자(또는 시스템) 환경변수에서 읽어 Tomcat에만 넘긴다.
    값은 화면에 출력하지 않는다. 이 파일에 비밀값을 적지 않는다.

  사용법 (프로젝트 폴더에서):
    powershell -ExecutionPolicy Bypass -File scripts\dev-tomcat.ps1                 # 보통 실행, 8090 포트
    powershell -ExecutionPolicy Bypass -File scripts\dev-tomcat.ps1 -NoApiKey       # 검증: 키 없이 (화면이 DB만 읽는지)
    powershell -ExecutionPolicy Bypass -File scripts\dev-tomcat.ps1 -BaseUrl http://localhost:1/api/   # 검증: 일부러 실패
  끝낼 때는 Ctrl+C.
#>
param(
    [int]$Port = 8090,
    [string]$TomcatHome = 'C:\apache-tomcat-11.0.27',
    [switch]$NoApiKey,
    [string]$BaseUrl = ''
)
$ErrorActionPreference = 'Stop'

$project = Split-Path -Parent $PSScriptRoot
$war = Join-Path $project 'target\library-finder.war'
if (-not (Test-Path $war)) { throw "WAR가 없습니다. 먼저 Maven package를 실행하세요: $war" }
if (-not (Test-Path (Join-Path $TomcatHome 'bin\catalina.bat'))) { throw "Tomcat을 찾을 수 없습니다: $TomcatHome" }

# 1) 실행용 폴더 준비
$base = Join-Path $project '.dev-tomcat'
foreach ($dir in 'conf', 'logs', 'temp', 'webapps', 'work') {
    New-Item -ItemType Directory -Force -Path (Join-Path $base $dir) | Out-Null
}

# 2) 설정 복사(처음 한 번) 후 포트 변경: HTTP 포트 → $Port, 종료 포트는 끈다
$serverXml = Join-Path $base 'conf\server.xml'
if (-not (Test-Path $serverXml)) {
    Copy-Item (Join-Path $TomcatHome 'conf\*') (Join-Path $base 'conf') -Recurse -Force
}
$xml = [IO.File]::ReadAllText($serverXml)
$xml = $xml -replace 'port="\d+" protocol="HTTP/1.1"', "port=`"$Port`" protocol=`"HTTP/1.1`""
$xml = $xml -replace '<Server port="-?\d+"', '<Server port="-1"'
[IO.File]::WriteAllText($serverXml, $xml, (New-Object System.Text.UTF8Encoding($false)))

# 3) WAR 배포. 예전에 풀린 폴더는 Tomcat이 WAR 변경을 감지해(META-INF/war-tracker) 다시 푼다.
#    (PowerShell 5.1의 Remove-Item은 260자가 넘는 경로를 못 지우므로 직접 지우지 않는다)
Copy-Item $war (Join-Path $base 'webapps\library-finder.war') -Force

# 4) 앱 환경변수: 이 창에 없으면 Windows 사용자 → 시스템 환경변수 순서로 가져온다 (값은 출력하지 않음)
$names = 'D4L_AUTH_KEY', 'DB_URL', 'DB_USER', 'DB_PASSWORD', 'D4L_BASE_URL'
foreach ($name in $names) {
    if (-not [Environment]::GetEnvironmentVariable($name, 'Process')) {
        foreach ($scope in 'User', 'Machine') {
            $value = [Environment]::GetEnvironmentVariable($name, $scope)
            if ($value) {
                [Environment]::SetEnvironmentVariable($name, $value, 'Process')
                break
            }
        }
    }
}
if ($NoApiKey) {
    [Environment]::SetEnvironmentVariable('D4L_AUTH_KEY', $null, 'Process')
    Write-Host '검증 모드: D4L_AUTH_KEY 없이 시작합니다.'
}
if ($BaseUrl) {
    $env:D4L_BASE_URL = $BaseUrl
    Write-Host "검증 모드: D4L_BASE_URL = $BaseUrl"
}
$state = foreach ($name in $names) {
    if ([Environment]::GetEnvironmentVariable($name, 'Process')) { "$name=설정됨" } else { "$name=없음" }
}
Write-Host ('환경변수: ' + ($state -join ', '))

# 5) JAVA_HOME이 없으면 PATH의 java로 정한다 (catalina.bat이 요구함)
if (-not $env:JAVA_HOME) {
    $java = (Get-Command java -ErrorAction Stop).Source
    $env:JAVA_HOME = Split-Path -Parent (Split-Path -Parent $java)
}
$env:CATALINA_HOME = $TomcatHome
$env:CATALINA_BASE = $base

Write-Host "Tomcat 시작: http://localhost:$Port/library-finder/health"
& (Join-Path $TomcatHome 'bin\catalina.bat') run
