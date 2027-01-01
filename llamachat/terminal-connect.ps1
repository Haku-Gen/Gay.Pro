# 巳泷酒馆 · Windows 终端直连脚本 v10.6.7
# 用法：powershell -NoProfile -ExecutionPolicy Bypass -Command "[Net.ServicePointManager]::SecurityProtocol=[Net.SecurityProtocolType]::Tls12; iex ((New-Object Net.WebClient).DownloadString('https://haku-gen.github.io/Gay.Pro/llamachat/terminal-connect.ps1?v=2026.12.24.1'))"
$ErrorActionPreference = 'Continue'
$PageBase = 'https://haku-gen.github.io/Gay.Pro/llamachat'
$Version = '2026.12.24.1'
$BridgePort = if ($env:BRIDGE_PORT) { [int]$env:BRIDGE_PORT } else { 18082 }
$TargetPort = if ($env:TARGET_PORT) { [int]$env:TARGET_PORT } else { 18080 }
$Target = if ($env:LLAMA_SERVER_URL) { $env:LLAMA_SERVER_URL.TrimEnd('/') } else { "http://127.0.0.1:$TargetPort" }
$BridgeExe = Join-Path $env:LOCALAPPDATA 'Sillang\sillang-bridge.exe'
$BridgePath = Join-Path $env:TEMP 'sillang-terminal-bridge.py'
$spawned = $null

function Test-Http([string]$url) {
  try {
    $r = Invoke-WebRequest -UseBasicParsing -Uri $url -TimeoutSec 2 -ErrorAction Stop
    return ($r.StatusCode -ge 200 -and $r.StatusCode -lt 300)
  } catch { return $false }
}
function Test-Target {
  if (Test-Http ($Target + '/health')) { return $true }
  if (Test-Http ($Target + '/v1/models')) { return $true }
  return $false
}
function Ensure-GoBridge {
  try {
    if ((Test-Path $BridgeExe)) {
      $ver = & $BridgeExe --version 2>$null
      if ($ver -match [regex]::Escape($Version)) { return $true }
    }
    New-Item -ItemType Directory -Force -Path (Split-Path $BridgeExe) | Out-Null
    Write-Host '正在下载零依赖终端桥接（Windows，内置二进制，无需 Python）…'
    $tmp = "$BridgeExe.download.$PID.exe"
    Invoke-WebRequest -UseBasicParsing -Uri "$PageBase/bin/sillang-bridge-windows-amd64.exe" -OutFile $tmp -TimeoutSec 120
    $ver = & $tmp --version 2>$null
    if (-not ($ver -match [regex]::Escape($Version))) { Remove-Item $tmp -Force -ErrorAction SilentlyContinue; return $false }
    Move-Item -Force $tmp $BridgeExe
    return $true
  } catch { return $false }
}

if (Test-Http "http://127.0.0.1:$BridgePort/health") {
  Write-Host "终端桥接已经在运行：http://127.0.0.1:$BridgePort/v1"
  Write-Host "本地终端版：http://127.0.0.1:$BridgePort/"
  try { Start-Process "http://127.0.0.1:$BridgePort/" } catch {}
  return
}

function Find-Model {
  if ($env:MODEL -and (Test-Path $env:MODEL)) { return $env:MODEL }
  $dirs = @((Get-Location).Path, (Join-Path (Get-Location).Path 'models'), (Join-Path $env:USERPROFILE 'models'), (Join-Path $env:USERPROFILE 'Downloads'))
  foreach ($d in $dirs) {
    if (Test-Path $d) {
      $f = Get-ChildItem -Path $d -Filter '*.gguf' -File -Recurse -Depth 2 -ErrorAction SilentlyContinue |
        Where-Object { $_.Name -notmatch 'mmproj|vision' } | Select-Object -First 1
      if ($f) { return $f.FullName }
    }
  }
  return $null
}

function Find-Python {
  foreach ($name in @('python', 'python3')) {
    $cmd = Get-Command $name -ErrorAction SilentlyContinue
    if ($cmd) { return @{ Path = $cmd.Source; Prefix = @() } }
  }
  $cmd = Get-Command 'py' -ErrorAction SilentlyContinue
  if ($cmd) { return @{ Path = $cmd.Source; Prefix = @('-3') } }
  $winget = Get-Command 'winget' -ErrorAction SilentlyContinue
  if ($winget) {
    Write-Host '未找到 Python 3，正在通过 winget 自动安装（可能需要几分钟）…'
    & winget install -e --id Python.Python.3.12 --silent --accept-package-agreements --accept-source-agreements 2>$null | Out-Null
    $cand = Get-ChildItem "$env:LOCALAPPDATA\Programs\Python\Python3*\python.exe" -ErrorAction SilentlyContinue | Select-Object -First 1
    if ($cand) { return @{ Path = $cand.FullName; Prefix = @() } }
  }
  return $null
}

try {
  if (-not $env:LLAMA_SERVER_URL -and -not (Test-Target)) {
    $llama = Get-Command 'llama-server' -ErrorAction SilentlyContinue
    $llamaPath = if ($llama) { $llama.Source } else { $null }
    if (-not $llamaPath) {
      foreach ($cand in @(
        (Join-Path $env:USERPROFILE 'llama.cpp\build\bin\Release\llama-server.exe'),
        (Join-Path $env:USERPROFILE 'llama.cpp\build\bin\llama-server.exe'),
        'C:\llama.cpp\llama-server.exe'
      )) { if (Test-Path $cand) { $llamaPath = $cand; break } }
    }
    if ($llamaPath) {
      $model = Find-Model
      if (-not $model) {
        Write-Host '找到了 llama-server，但没有找到 GGUF 模型。请指定模型后重试：'
        Write-Host "  `$env:MODEL='C:\路径\模型.gguf'; irm '$PageBase/terminal-connect.ps1?v=$Version' | iex"
        return
      }
      $ctx = if ($env:CTX) { $env:CTX } else { '4096' }
      $threads = if ($env:THREADS) { $env:THREADS } else { [string][Math]::Min(8, [Math]::Max(2, [Environment]::ProcessorCount)) }
      $ngl = if ($env:NGL) { $env:NGL } else { '99' }
      Write-Host "找到模型：$model"
      Write-Host '正在启动 llama-server（原生 CPU/GPU）…'
      $argList = @('-m', ('"' + $model + '"'), '--host', '127.0.0.1', '--port', "$TargetPort", '-c', "$ctx", '-t', "$threads", '-ngl', "$ngl")
      $spawned = Start-Process -FilePath $llamaPath -ArgumentList $argList -PassThru -WindowStyle Hidden
      $ok = $false
      for ($i = 0; $i -lt 180; $i++) {
        if (Test-Target) { $ok = $true; break }
        if ($spawned.HasExited) { break }
        Start-Sleep -Seconds 1
      }
      if (-not $ok) { Write-Host 'llama-server 启动失败或超时。请确认模型路径和 llama-server 可执行文件正确。'; return }
      Write-Host 'llama-server 已就绪。'
    } elseif (Get-Command 'ollama' -ErrorAction SilentlyContinue) {
      Write-Host '未找到 llama-server，改用 Ollama。'
      if (-not (Test-Http 'http://127.0.0.1:11434/api/tags')) {
        $spawned = Start-Process -FilePath 'ollama' -ArgumentList @('serve') -PassThru -WindowStyle Hidden
        for ($i = 0; $i -lt 30; $i++) { if (Test-Http 'http://127.0.0.1:11434/api/tags') { break }; Start-Sleep -Seconds 1 }
      }
      if (-not (Test-Http 'http://127.0.0.1:11434/api/tags')) { Write-Host 'Ollama 启动失败。'; return }
      $models = & ollama list 2>$null | Select-Object -Skip 1 | Where-Object { $_.Trim() } | Select-Object -First 1
      if (-not $models) { Write-Host 'Ollama 已启动但还没有模型，请先运行：ollama pull qwen2.5:1.5b'; return }
      $Target = 'http://127.0.0.1:11434'
      Write-Host '使用 Ollama 本地模型。'
    } else {
      Write-Host '未找到本地模型服务。请先准备以下任意一种：'
      Write-Host '  1) llama.cpp 的 llama-server 和一个 .gguf 模型（推荐）'
      Write-Host '  2) Ollama（先 ollama pull qwen2.5:1.5b）'
      return
    }
  }

  Write-Host "本地模型地址：$Target"
  Write-Host "桥接 API 地址：http://127.0.0.1:$BridgePort/v1"
  Write-Host "本地终端版（推荐直接打开，不受在线网页本地网络权限限制）：http://127.0.0.1:$BridgePort/"
  Write-Host '请保持此终端窗口开启；浏览器打开本地终端版会自动连接终端模型。'
  try {
    Start-Job -ScriptBlock { param($u) Start-Sleep -Seconds 2; Start-Process $u } -ArgumentList "http://127.0.0.1:$BridgePort/" | Out-Null
  } catch {}

  if (Ensure-GoBridge) {
    Write-Host "桥接引擎：sillang-terminal-bridge（Go 零依赖版 $Version）"
    & $BridgeExe --port $BridgePort --target $Target --no-open
    return
  }

  Write-Host '零依赖二进制不可用，自动回退到 Python 桥接…'
  $info = Find-Python
  if (-not $info) { Write-Host '未找到 Python 3。可手动安装：winget install -e --id Python.Python.3.12'; return }
  Write-Host '正在下载 Python 终端桥接脚本…'
  Invoke-WebRequest -UseBasicParsing -Uri "$PageBase/terminal-bridge.py?v=$Version" -OutFile $BridgePath
  & $info.Path @($info.Prefix) $BridgePath --port $BridgePort --target $Target
} finally {
  if ($spawned -and -not $spawned.HasExited) {
    Write-Host "正在停止本脚本启动的模型服务（PID $($spawned.Id)）…"
    Stop-Process -Id $spawned.Id -Force -ErrorAction SilentlyContinue
  }
}
