#compiles the game and runs the self-contained extra-credit unit tests
$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
New-Item -ItemType Directory -Force bin, evidence | Out-Null
javac -d bin (Get-ChildItem -Path .\src -Recurse -Filter *.java).FullName
if ($LASTEXITCODE -ne 0) { throw 'Game compilation failed.' }
javac -cp bin -d bin .\test\GameTests.java
if ($LASTEXITCODE -ne 0) { throw 'Test compilation failed.' }
java -cp bin GameTests | Tee-Object -FilePath .\evidence\test-results.txt
if ($LASTEXITCODE -ne 0) { throw 'One or more unit tests failed.' }
Copy-Item .\logs\game.log .\evidence\sample-game.log -Force
Write-Host 'Results: evidence/test-results.txt'
Write-Host 'Game logs: evidence/sample-game.log'
