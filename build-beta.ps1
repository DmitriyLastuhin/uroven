# Автоматический выпуск локальной беты «Уровня».
#
# Что делает скрипт:
#   1. повышает versionCode на 1 и ставит versionName «бета-<номер>»;
#   2. запускает модульные тесты, Android Lint и release-сборку;
#   3. подписывает APK ключом пользователя и проверяет подпись и zipalign;
#   4. сохраняет betas\uroven-beta-<номер>.apk и SHA-256;
#   5. устанавливает бету на подключённый телефон;
#   6. коммитит изменения в beta и отправляет их на GitHub.
#
# Запуск из корня проекта или из любого каталога:
#   powershell.exe -NoProfile -ExecutionPolicy Bypass -File D:\VibeCoding\uroven\build-beta.ps1
#
# Необязательные параметры:
#   -NoInstall       не устанавливать на телефон;
#   -NoPush          не отправлять на GitHub (коммит всё равно будет, если нет -NoCommit);
#   -NoCommit        не делать коммит и push;
#   -CommitMessage   текст коммита вместо «Бета N».
#
# Скрипт не создаёт GitHub Release и не меняет публичные ветки release/main.

param(
    [switch]$NoInstall,
    [switch]$NoPush,
    [switch]$NoCommit,
    [string]$CommitMessage = ''
)

$ErrorActionPreference = 'Stop'
$Root = $PSScriptRoot
$tools = 'D:\VibeCoding\.tools'
$serial = 'R5CX80SGQXR'
$package = 'com.noillicedert.uroven'

$git = 'C:\Program Files\Git\cmd\git.exe'
if (-not (Test-Path -LiteralPath $git)) {
    $git = (Get-Command git -ErrorAction Stop).Source
}
$adb = Join-Path $tools 'sdk\platform-tools\adb.exe'
$apksigner = Join-Path $tools 'sdk\build-tools\36.0.0\apksigner.bat'
$zipalign = Join-Path $tools 'sdk\build-tools\36.0.0\zipalign.exe'
$gh = 'C:\Program Files\GitHub CLI\gh.exe'
if (-not (Test-Path -LiteralPath $gh)) {
    $gh = (Get-Command gh -ErrorAction Stop).Source
}
$gradle = Join-Path $tools 'gradle-9.9.2\bin\gradle.bat'

$env:JAVA_HOME = Join-Path $tools 'jdk\jdk-17.0.21.1+2'
$env:ANDROID_HOME = Join-Path $tools 'sdk'
$env:ANDROID_SDK_ROOT = $env:ANDROID_HOME
$env:ANDROID_USER_HOME = Join-Path $tools 'android-home'
$env:GRADLE_USER_HOME = Join-Path $tools 'gradle-home'
$env:TMP = Join-Path $tools 'tmp'
$env:TEMP = $env:TMP
$env:PATH = "$env:JAVA_HOME\bin;$env:ANDROID_HOME\platform-tools;" +
        "$tools\sdk\build-tools\36.0.0;$tools\gradle-9.9.2\bin;$env:PATH"

# Запуск .bat/.exe с выводом в консоль. Иначе PowerShell может принять
# предупреждения Git/Gradle в stderr за исключение при ErrorActionPreference=Stop.
function Invoke-Logged {
    param(
        [Parameter(Mandatory = $true)][string]$FilePath,
        [Parameter(Mandatory = $true)][string[]]$Arguments
    )
    $previous = $ErrorActionPreference
    $ErrorActionPreference = 'Continue'
    try {
        & $FilePath @Arguments 2>&1 | ForEach-Object { Write-Host $_ }
        return $LASTEXITCODE
    } finally {
        $ErrorActionPreference = $previous
    }
}

if ($NoCommit) {
    $NoPush = $true
}

$branch = (& $git -C $Root rev-parse --abbrev-ref HEAD | Select-Object -First 1).Trim()
if ($LASTEXITCODE -ne 0) {
    throw "Не удалось определить ветку Git в $Root."
}
if ($branch -ne 'beta') {
    throw "Бета собирается только из ветки beta. Сейчас выбрана: $branch."
}

$gradlePath = Join-Path $Root 'source\app\build.gradle.kts'
$originalGradle = [System.IO.File]::ReadAllText($gradlePath)
$codeMatch = [regex]::Match($originalGradle,
        '(?m)^(?<indent>[ \t]*)versionCode[ \t]*=[ \t]*(?<value>\d+)[ \t]*(?<eol>\r?)$')
$nameMatch = [regex]::Match($originalGradle,
        '(?m)^(?<indent>[ \t]*)versionName[ \t]*=[ \t]*"[^"]*"[ \t]*(?<eol>\r?)$')
if (-not $codeMatch.Success -or -not $nameMatch.Success) {
    throw "Не найдены versionCode/versionName в $gradlePath."
}

$nextCode = [int]$codeMatch.Groups['value'].Value + 1
$nextName = "бета-$nextCode"
$updatedGradle = [regex]::Replace($originalGradle,
        '(?m)^(?<indent>[ \t]*)versionCode[ \t]*=[ \t]*\d+[ \t]*(?<eol>\r?)$',
        '${indent}versionCode = ' + $nextCode + '${eol}')
$updatedGradle = [regex]::Replace($updatedGradle,
        '(?m)^(?<indent>[ \t]*)versionName[ \t]*=[ \t]*"[^"]*"[ \t]*(?<eol>\r?)$',
        '${indent}versionName = "' + $nextName + '"${eol}')

$utf8NoBom = [System.Text.UTF8Encoding]::new($false)
[System.IO.File]::WriteAllText($gradlePath, $updatedGradle, $utf8NoBom)
$committed = $false

try {
    $source = Join-Path $Root 'source'
    Push-Location $source
    try {
        $gradleExit = Invoke-Logged $gradle @(
                ':app:testDebugUnitTest', ':app:lintRelease', ':app:assembleRelease',
                '--console=plain', '--no-daemon')
    } finally {
        Pop-Location
    }
    if ($gradleExit -ne 0) {
        throw "Gradle завершился с кодом $gradleExit. Версия возвращена к исходной."
    }

    $apkDir = Join-Path $source 'app\build\outputs\apk\release'
    $meta = Get-Content -LiteralPath (Join-Path $apkDir 'output-metadata.json') `
            -Raw -Encoding UTF8 | ConvertFrom-Json
    $element = $meta.elements[0]
    if ([int]$element.versionCode -ne $nextCode -or
            [string]$element.versionName -ne $nextName) {
        throw "Metadata собрана не с той версией: $($element.versionCode) $($element.versionName)."
    }
    $unsignedApk = Join-Path $apkDir 'app-release-unsigned.apk'
    if (-not (Test-Path -LiteralPath $unsignedApk)) {
        throw "Не найден собранный APK: $unsignedApk"
    }

    $keyDir = 'D:\VibeCoding\prognoz-transporta\keystore'
    $keyStore = Join-Path $keyDir 'dmitriylastuhin.jks'
    $passFile = Join-Path $keyDir 'dmitriylastuhin.pass'
    $env:UROVEN_KEYSTORE_PASS = (Get-Content -LiteralPath $passFile -Raw -Encoding UTF8).Trim()
    $env:UROVEN_KEY_PASS = $env:UROVEN_KEYSTORE_PASS
    $signedTemp = Join-Path $env:TEMP "uroven-beta-$nextCode-signed.apk"
    if (Test-Path -LiteralPath $signedTemp) {
        Remove-Item -LiteralPath $signedTemp -Force
    }

    $signExit = Invoke-Logged $apksigner @(
            'sign', '--in', $unsignedApk, '--out', $signedTemp,
            '--ks', $keyStore, '--ks-key-alias', 'dmitriylastuhin',
            '--ks-pass', 'env:UROVEN_KEYSTORE_PASS',
            '--key-pass', 'env:UROVEN_KEY_PASS')
    if ($signExit -ne 0) {
        throw "apksigner sign завершился с кодом $signExit."
    }

    $verification = & $apksigner verify --verbose --print-certs $signedTemp 2>&1
    $verifyExit = $LASTEXITCODE
    $verifyText = ($verification | Out-String)
    if ($verifyExit -ne 0 -or $verifyText -notmatch 'CN=DmitriLastuhin' -or
            $verifyText -notmatch 'd3dc06a893037ce87752e1d85da1a69bf313370b75e1cdf3de965ccc6a6965e5') {
        throw "Итоговый APK не прошёл проверку подписи.`n$verifyText"
    }
    $alignExit = Invoke-Logged $zipalign @('-c', '4', $signedTemp)
    if ($alignExit -ne 0) {
        throw "zipalign -c 4 завершился с кодом $alignExit."
    }

    $betaDir = Join-Path $Root 'betas'
    New-Item -ItemType Directory -Path $betaDir -Force | Out-Null
    $betaFile = Join-Path $betaDir "uroven-beta-$nextCode.apk"
    Copy-Item -LiteralPath $signedTemp -Destination $betaFile -Force
    Remove-Item -LiteralPath $signedTemp -Force
    $hash = (Get-FileHash -LiteralPath $betaFile -Algorithm SHA256).Hash.ToLowerInvariant()
    Set-Content -LiteralPath (Join-Path $betaDir "SHA256SUMS-beta-$nextCode.txt") `
            -Value "$hash  uroven-beta-$nextCode.apk" -Encoding ASCII

    $installed = $false
    $installNote = 'установка пропущена (-NoInstall)'
    if (-not $NoInstall) {
        $previous = $ErrorActionPreference
        $ErrorActionPreference = 'Continue'
        try {
            $state = (& $adb -s $serial get-state 2>$null | Select-Object -First 1)
            $stateExit = $LASTEXITCODE
        } finally {
            $ErrorActionPreference = $previous
        }
        if ($stateExit -ne 0 -or ([string]$state).Trim() -ne 'device') {
            $installNote = "телефон $serial не подключён — установка пропущена"
            Write-Warning $installNote
        } else {
            $installExit = Invoke-Logged $adb @('-s', $serial, 'install', '-r', $betaFile)
            if ($installExit -ne 0) {
                throw "adb не установил APK на $serial (код $installExit)."
            }
            $installed = $true
            $installNote = 'установлена на телефон'
        }
    }

    if (-not $NoCommit) {
        $addExit = Invoke-Logged $git @('-C', $Root, 'add', '-A')
        if ($addExit -ne 0) {
            throw "git add завершился с кодом $addExit."
        }
        $staged = (& $git -C $Root diff --cached --name-only)
        if (-not $staged) {
            throw 'Нет изменений для коммита.'
        }
        $message = if ([string]::IsNullOrWhiteSpace($CommitMessage)) {
            "Бета $nextCode"
        } else {
            $CommitMessage
        }
        $commitExit = Invoke-Logged $git @('-C', $Root, 'commit', '-m', $message)
        if ($commitExit -ne 0) {
            throw "git commit завершился с кодом $commitExit."
        }
        $committed = $true
    }

    $pushed = $false
    if (-not $NoPush) {
        $previous = $ErrorActionPreference
        $ErrorActionPreference = 'Continue'
        try {
            $token = (& $gh auth token 2>$null | Select-Object -First 1)
            $tokenExit = $LASTEXITCODE
        } finally {
            $ErrorActionPreference = $previous
        }
        if ($tokenExit -ne 0 -or [string]::IsNullOrWhiteSpace($token)) {
            throw 'Нет токена GitHub CLI (gh auth token). Коммит создан локально, push не выполнен.'
        }
        $token = ([string]$token).Trim()
        $basic = [Convert]::ToBase64String(
                [System.Text.Encoding]::ASCII.GetBytes("x-access-token:$token"))
        $oldCount = $env:GIT_CONFIG_COUNT
        $oldKey = $env:GIT_CONFIG_KEY_0
        $oldValue = $env:GIT_CONFIG_VALUE_0
        $oldPrompt = $env:GIT_TERMINAL_PROMPT
        $env:GIT_CONFIG_COUNT = '1'
        $env:GIT_CONFIG_KEY_0 = 'http.extraHeader'
        $env:GIT_CONFIG_VALUE_0 = "Authorization: Basic $basic"
        $env:GIT_TERMINAL_PROMPT = '0'
        try {
            $pushExit = Invoke-Logged $git @('-C', $Root, 'push', 'origin', 'beta')
        } finally {
            if ($null -eq $oldCount) {
                Remove-Item Env:GIT_CONFIG_COUNT -ErrorAction SilentlyContinue
            } else { $env:GIT_CONFIG_COUNT = $oldCount }
            if ($null -eq $oldKey) {
                Remove-Item Env:GIT_CONFIG_KEY_0 -ErrorAction SilentlyContinue
            } else { $env:GIT_CONFIG_KEY_0 = $oldKey }
            if ($null -eq $oldValue) {
                Remove-Item Env:GIT_CONFIG_VALUE_0 -ErrorAction SilentlyContinue
            } else { $env:GIT_CONFIG_VALUE_0 = $oldValue }
            if ($null -eq $oldPrompt) {
                Remove-Item Env:GIT_TERMINAL_PROMPT -ErrorAction SilentlyContinue
            } else { $env:GIT_TERMINAL_PROMPT = $oldPrompt }
        }
        if ($pushExit -ne 0) {
            throw "git push завершился с кодом $pushExit. Коммит остался локально."
        }
        $head = (& $git -C $Root rev-parse HEAD | Select-Object -First 1).Trim()
        $remote = (& $git -C $Root ls-remote origin refs/heads/beta |
                Select-Object -First 1) -split '\s+'
        if ([string]$remote[0] -ne $head) {
            throw 'Не подтверждено, что GitHub beta указывает на новый коммит.'
        }
        $pushed = $true
    }

    Write-Host ''
    Write-Host "Готово: $nextName, versionCode $nextCode."
    Write-Host "APK: $betaFile"
    Write-Host "SHA-256: $hash"
    Write-Host "Телефон: $installNote."
    if ($NoCommit) {
        Write-Host 'Git: коммит не создавался (-NoCommit).'
    } elseif ($pushed) {
        Write-Host 'Git: коммит создан и отправлен в origin/beta.'
    } elseif ($NoPush) {
        Write-Host 'Git: коммит создан локально, push пропущен (-NoPush).'
    } else {
        Write-Host 'Git: коммит создан; push пропущен вместе с -NoCommit.'
    }
    Write-Host 'GitHub Release не создавался.'
} catch {
    if (-not $committed) {
        [System.IO.File]::WriteAllText($gradlePath, $originalGradle, $utf8NoBom)
        Write-Warning 'Исходные versionCode/versionName восстановлены, коммит не создан.'
    }
    throw
} finally {
    Remove-Item Env:UROVEN_KEYSTORE_PASS -ErrorAction SilentlyContinue
    Remove-Item Env:UROVEN_KEY_PASS -ErrorAction SilentlyContinue
}
