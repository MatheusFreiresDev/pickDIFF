# Gera o pacote do PickDiff para Windows: uma pasta com um Java próprio (jlink)
# e um zip pronto para enviar. Quem recebe não precisa instalar Java nem Maven.
#
# Uso, na raiz do projeto:
#   powershell -ExecutionPolicy Bypass -File scripts\empacotar.ps1
#
# Resultado: target\PickDiff\ e target\PickDiff-windows.zip

$ErrorActionPreference = 'Stop'
$root = Split-Path $PSScriptRoot -Parent
Set-Location $root

if (-not $env:JAVA_HOME) {
    throw 'Defina JAVA_HOME apontando para o JDK 25 (veja o README).'
}

# O jlink não sobrescreve uma imagem existente: apaga a anterior.
# (Não usamos "mvn clean" porque um PickDiff aberto via javafx:run trava arquivos de target\classes.)
foreach ($old in 'target\PickDiff', 'target\PickDiff-windows.zip') {
    if (Test-Path $old) { Remove-Item $old -Recurse -Force }
}

& .\mvnw.cmd -B -q compile javafx:jlink@pacote  # @pacote: sem o "Ao vivo"
if ($LASTEXITCODE -ne 0) { throw "O Maven falhou (código $LASTEXITCODE)." }

# Atalho na raiz do pacote. javaw = sem a janela preta de console.
$launcher = "@echo off`r`n" +
    "start `"`" `"%~dp0bin\javaw.exe`" --enable-native-access=javafx.graphics " +
    "-m io.github.matheusfreiresdev.pickdiff/io.github.matheusfreiresdev.pickdiff.PickDiffApp`r`n"
[IO.File]::WriteAllText((Join-Path $root 'target\PickDiff\Abrir PickDiff.bat'), $launcher, [Text.Encoding]::ASCII)

# O zip do plugin foi feito antes do atalho existir: refaz com o atalho incluído
Compress-Archive -Path 'target\PickDiff' -DestinationPath 'target\PickDiff-windows.zip' -Force

$size = (Get-Item 'target\PickDiff-windows.zip').Length / 1MB
Write-Host ("Pacote pronto: target\PickDiff-windows.zip ({0:N1} MB)" -f $size)
