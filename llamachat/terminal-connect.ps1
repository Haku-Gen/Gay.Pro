# 巳泷酒馆 · Windows 终端直连脚本
# 用法：powershell -NoProfile -ExecutionPolicy Bypass -Command "[Net.ServicePointManager]::SecurityProtocol=[Net.SecurityProtocolType]::Tls12; iex ((New-Object Net.WebClient).DownloadString('https://haku-gen.github.io/Gay.Pro/llamachat/terminal-connect.ps1?v=2026.12.23.11'))"
$ErrorActionPreference = 'Continue'
$PageBase = 'https://haku-gen.github.io/Gay.Pro/llamachat'
$Version = '2026.12.23.11'
$BridgePort = if ($env:BRIDGE_PORT) { [int]$env:BRIDGE_PORT } else { 18082 }
$TargetPort = if ($env:TARGET_PORT) { [int]$env:TARGET_PORT } else { 18080 }
$Target = if ($env:LLAMA_SERVER_URL) { $env:LLAMA_SERVER_URL.TrimEnd('/') } else { "http://127.0.0.1:$TargetPort" }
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

$py = $null
$pyPrefix = @()
foreach ($name in @('python', 'python3')) {
  $cmd = Get-Command $name -ErrorAction SilentlyContinue
  if ($cmd) { $py = $cmd.Source; break }
}
if (-not $py) {
  $cmd = Get-Command 'py' -ErrorAction SilentlyContinue
  if ($cmd) { $py = $cmd.Source; $pyPrefix = @('-3') }
}
if (-not $py) {
  $winget = Get-Command 'winget' -ErrorAction SilentlyContinue
  if ($winget) {
    Write-Host '未找到 Python 3，正在通过 winget 自动安装（可能需要几分钟）…'
    & winget install -e --id Python.Python.3.12 --silent --accept-package-agreements --accept-source-agreements 2>$null | Out-Null
    $cand = Get-ChildItem "$env:LOCALAPPDATA\Programs\Python\Python3*\python.exe" -ErrorAction SilentlyContinue | Select-Object -First 1
    if ($cand) { $py = $cand.FullName }
  }
}
if (-not $py) {
  Write-Host '未找到 Python 3。请先安装：winget install -e --id Python.Python.3.12，然后重新打开终端运行本命令。'
  return
}

if (Test-Http "http://127.0.0.1:$BridgePort/health") {
  Write-Host "终端桥接已经在运行：http://127.0.0.1:$BridgePort/v1"
  Write-Host "请打开本地终端版：http://127.0.0.1:$BridgePort/"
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
      $threads = if ($env:THREADS) { $env:THREADS } else { '4' }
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
      if (-not $ok) {
        Write-Host 'llama-server 启动失败或超时。请确认模型路径和 llama-server 可执行文件正确。'
        return
      }
      Write-Host 'llama-server 已就绪。'
    } elseif (Get-Command 'ollama' -ErrorAction SilentlyContinue) {
      Write-Host '未找到 llama-server，改用 Ollama。'
      if (-not (Test-Http 'http://127.0.0.1:11434/api/tags')) {
        $spawned = Start-Process -FilePath 'ollama' -ArgumentList @('serve') -PassThru -WindowStyle Hidden
        for ($i = 0; $i -lt 30; $i++) {
          if (Test-Http 'http://127.0.0.1:11434/api/tags') { break }
          Start-Sleep -Seconds 1
        }
      }
      if (-not (Test-Http 'http://127.0.0.1:11434/api/tags')) {
        Write-Host 'Ollama 启动失败。'; return
      }
      $models = & ollama list 2>$null | Select-Object -Skip 1 | Where-Object { $_.Trim() } | Select-Object -First 1
      if (-not $models) {
        Write-Host 'Ollama 已启动但还没有模型，请先运行：ollama pull qwen2.5:1.5b'
        return
      }
      $Target = 'http://127.0.0.1:11434'
      Write-Host '使用 Ollama 本地模型。'
    } else {
      Write-Host '未找到本地模型服务。请先准备以下任意一种：'
      Write-Host '  1) llama.cpp 的 llama-server 和一个 .gguf 模型（推荐）'
      Write-Host '  2) Ollama（先 ollama pull qwen2.5:1.5b）'
      return
    }
  }

  Write-Host '正在下载终端桥接脚本…'
  Invoke-WebRequest -UseBasicParsing -Uri "$PageBase/terminal-bridge.py?v=$Version" -OutFile $BridgePath
  Write-Host "本地模型地址：$Target"
  Write-Host "桥接 API 地址：http://127.0.0.1:$BridgePort/v1"
  Write-Host "本地终端版（推荐直接打开，不受在线网页本地网络权限限制）：http://127.0.0.1:$BridgePort/"
  Write-Host '请保持此终端窗口开启；浏览器打开本地终端版会自动连接终端模型。'
  try {
    Start-Job -ScriptBlock { param($u) Start-Sleep -Seconds 2; Start-Process $u } -ArgumentList "http://127.0.0.1:$BridgePort/" | Out-Null
  } catch {}
  & $py @pyPrefix $BridgePath --port $BridgePort --target $Target
} finally {
  if ($spawned -and -not $spawned.HasExited) {
    Write-Host "正在停止本脚本启动的模型服务（PID $($spawned.Id)）…"
    Stop-Process -Id $spawned.Id -Force -ErrorAction SilentlyContinue
  }
}
