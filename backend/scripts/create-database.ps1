$ErrorActionPreference = 'Stop'

$psqlCommand = Get-Command psql -ErrorAction SilentlyContinue
if ($psqlCommand) {
    $postgresBin = Split-Path $psqlCommand.Source
}
else {
    $postgresBin = 'C:\Program Files\PostgreSQL\18\bin'
}

$createdbPath = Join-Path $postgresBin 'createdb.exe'

if (-not (Test-Path $createdbPath)) {
    throw "PostgreSQL createdb.exe was not found beside psql.exe: $createdbPath"
}

Write-Output 'Creating the smartcanteen database. Enter the local postgres account password when prompted.'
& $createdbPath --host=localhost --username=postgres --maintenance-db=postgres --encoding=UTF8 --template=template0 --password smartcanteen

if ($LASTEXITCODE -ne 0) {
    throw "Database creation failed with exit code $LASTEXITCODE."
}

Write-Output 'Database smartcanteen is ready.'
