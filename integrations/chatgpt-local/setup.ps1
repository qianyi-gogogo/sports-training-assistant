$ErrorActionPreference = "Stop"
Set-Location $PSScriptRoot
if (-not (Get-Command node -ErrorAction SilentlyContinue)) { throw "Install Node.js 22.12+ first." }
node -e "if (+process.versions.node.split('.')[0] < 22 || (process.versions.node.startsWith('22.') && +process.versions.node.split('.')[1] < 12)) process.exit(1)"
if ($LASTEXITCODE -ne 0) { throw "Node.js 22.12+ is required." }
$revision = "0a36fefeb913055c8c7a1a29b63d82b96b2e841a"
if (-not (Test-Path "devkit/.git")) {
    git clone https://github.com/openai/sign-in-with-chatgpt-devkit.git devkit
    if ($LASTEXITCODE -ne 0) { throw "Unable to download the official DevKit." }
}
Set-Location devkit
git checkout --detach $revision
if ($LASTEXITCODE -ne 0) { throw "Unable to select the reviewed DevKit version." }
npm.cmd ci --ignore-scripts --workspace @siwc/local --include-workspace-root
if ($LASTEXITCODE -ne 0) { throw "Dependency installation failed." }
npm.cmd run build -w @siwc/local
if ($LASTEXITCODE -ne 0) { throw "DevKit build failed." }
Write-Host "ChatGPT local integration installed."
