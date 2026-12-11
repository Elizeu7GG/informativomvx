$ErrorActionPreference = 'Stop'
$shaEsperado = '1814C7CB890CD89A96A5F296AA8166E372EB032FE98A264BFA1FB2E81675FD4C'
$pastaPartes = Join-Path $PSScriptRoot 'midia\video-encerramento'
$pastaDestino = Join-Path $PSScriptRoot 'app\src\main\res\raw'
$destino = Join-Path $pastaDestino 'mundivox_2026.mp4'
if (Test-Path -LiteralPath $destino) {
    if ((Get-FileHash -LiteralPath $destino -Algorithm SHA256).Hash -eq $shaEsperado) {
        Write-Host 'O vídeo completo já está no local correto e passou na verificação.'
        exit 0
    }
    throw "Já existe um arquivo diferente em $destino. Preserve-o e decida onde guardá-lo antes de continuar."
}
$partes = 1..3 | ForEach-Object { Join-Path $pastaPartes ('mundivox_2026.parte{0:D2}' -f $_) }
foreach ($parte in $partes) {
    if (-not (Test-Path -LiteralPath $parte -PathType Leaf)) { throw "Parte ausente: $parte" }
}
New-Item -ItemType Directory -Force -Path $pastaDestino | Out-Null
$temporario = Join-Path $pastaDestino ('mundivox_2026.' + [guid]::NewGuid().ToString('N') + '.tmp')
try {
    $saida = [System.IO.File]::Open($temporario, [System.IO.FileMode]::CreateNew)
    try {
        foreach ($parte in $partes) {
            $entrada = [System.IO.File]::OpenRead($parte)
            try { $entrada.CopyTo($saida) } finally { $entrada.Dispose() }
        }
    } finally { $saida.Dispose() }
    if ((Get-FileHash -LiteralPath $temporario -Algorithm SHA256).Hash -ne $shaEsperado) {
        throw 'As partes do vídeo falharam na verificação de integridade.'
    }
    [System.IO.File]::Move($temporario, $destino)
    Write-Host "Vídeo reconstruído e verificado em: $destino"
} finally {
    if (Test-Path -LiteralPath $temporario) { Remove-Item -LiteralPath $temporario }
}
