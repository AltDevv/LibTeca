# Inicializador para a instalacao local que usa o container MySQL existente.
param(
    [string]$Container = 'LibtecaMySQL',
    [ValidateRange(10,300)][int]$TempoLimite = 90,
    [switch]$SomenteBanco
)
$ErrorActionPreference = 'Stop'
$backend = Join-Path (Split-Path $PSScriptRoot -Parent) 'backend'
function Invoke-DockerLocal([string[]]$Argumentos) {
    # No PowerShell 5, stderr nativo pode virar excecao antes de ler o exit code.
    $ErrorActionPreference = 'Continue'
    $saida = @(& docker @Argumentos 2>&1)
    [pscustomobject]@{ Codigo = $LASTEXITCODE; Saida = $saida }
}
try {
    if (-not (Get-Command docker -ErrorAction SilentlyContinue)) {
        throw 'Docker nao encontrado. Este comando atende ao MySQL em Docker. Para outro servidor, inicie-o e use mvnw.cmd spring-boot:run.'
    }
    $dockerInfo = Invoke-DockerLocal @('info', '--format', '{{.ServerVersion}}')
    if ($dockerInfo.Codigo -ne 0) { throw 'Abra o Docker Desktop, aguarde iniciar e execute este comando novamente.' }
    $inspecao = Invoke-DockerLocal @('inspect', $Container)
    if ($inspecao.Codigo -ne 0) { throw "Container $Container nao encontrado. Nenhum banco sera criado ou substituido." }
    $estado = @(($inspecao.Saida -join "`n") | ConvertFrom-Json)[0]
    $portas = @($estado.HostConfig.PortBindings.'3306/tcp')
    if (-not ($portas | Where-Object { $_.HostPort -eq '3306' })) {
        throw "O container $Container nao publica a porta 3306. Confira o banco configurado antes de iniciar."
    }
    if ($estado.State.Paused) { throw "O container $Container esta pausado. Retome-o pelo Docker Desktop." }
    if (-not $estado.State.Running) {
        Write-Host "Iniciando o banco existente: $Container..."
        $partida = Invoke-DockerLocal @('start', $Container)
        if ($partida.Codigo -ne 0) { throw 'Nao foi possivel iniciar o MySQL. Confira os logs no Docker Desktop.' }
    }
    Write-Host 'Aguardando o MySQL ficar pronto...'
    $limite = (Get-Date).AddSeconds($TempoLimite)
    $pronto = $false
    do {
        $ping = Invoke-DockerLocal @('exec', $Container, 'mysqladmin', 'ping', '--silent', '--connect-timeout=2')
        if ($ping.Codigo -eq 0) { $pronto = $true; break }
        Start-Sleep -Seconds 1
    } while ((Get-Date) -lt $limite)
    if (-not $pronto) { throw "MySQL nao ficou pronto em $TempoLimite segundos. Consulte docker logs $Container." }
    Write-Host 'MySQL pronto na porta 3306. O banco e os arquivos existentes foram preservados.'
    if ($SomenteBanco) { exit 0 }
    $conexao = New-Object System.Net.Sockets.TcpClient
    try {
        $tentativa = $conexao.ConnectAsync('127.0.0.1',8080)
        try { $ocupada = $tentativa.Wait(1000) -and $conexao.Connected } catch { $ocupada = $false }
    } finally { $conexao.Dispose() }
    if ($ocupada) {
        throw 'A porta 8080 ja esta em uso. Se o LibTeca ja estiver aberto, acesse http://localhost:8080. Nao inicie uma segunda instancia.'
    }
    Write-Host 'Iniciando o LibTeca. Mantenha este terminal e o Docker Desktop abertos.'
    Push-Location $backend
    try { & '.\mvnw.cmd' spring-boot:run; $resultado = $LASTEXITCODE }
    finally { Pop-Location }
    exit $resultado
} catch {
    Write-Host "Nao foi possivel iniciar: $($_.Exception.Message)" -ForegroundColor Red
    exit 1
}
