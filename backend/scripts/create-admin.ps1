$ErrorActionPreference = 'Stop'

$javaHome = 'C:\Program Files\Eclipse Adoptium\jdk-21.0.13.10002-hotspot'
if (-not (Test-Path (Join-Path $javaHome 'bin\java.exe'))) {
    throw "JDK 21 was not found at $javaHome. Update this script to the installed JDK 21 path."
}

$adminName = Read-Host 'Administrator name'
$adminEmail = Read-Host 'Administrator email'
if ([string]::IsNullOrWhiteSpace($adminName) -or $adminName.Length -gt 120) {
    throw 'Administrator name must contain 1 to 120 characters.'
}
if ($adminEmail -notmatch '^[^\s@]+@[^\s@]+\.[^\s@]+$' -or $adminEmail.Length -gt 254) {
    throw 'Enter a valid administrator email address.'
}

$env:JAVA_HOME = $javaHome
$env:Path = "$javaHome\bin;$env:Path"
$env:DB_URL = 'jdbc:postgresql://localhost:5432/smartcanteen'
$env:DB_USERNAME = 'postgres'
$env:SPRING_MAIN_WEB_APPLICATION_TYPE = 'none'
$env:SMARTCANTEEN_BOOTSTRAP_ADMIN_ENABLED = 'true'
$env:SMARTCANTEEN_BOOTSTRAP_ADMIN_NAME = $adminName.Trim()
$env:SMARTCANTEEN_BOOTSTRAP_ADMIN_EMAIL = $adminEmail.Trim()

$jwtSecretBytes = New-Object byte[] 32
$randomNumberGenerator = [System.Security.Cryptography.RandomNumberGenerator]::Create()
$randomNumberGenerator.GetBytes($jwtSecretBytes)
$env:JWT_SECRET = [Convert]::ToBase64String($jwtSecretBytes)

$secureAdminPassword = $null
$secureDatabasePassword = $null
$adminPasswordPointer = [IntPtr]::Zero
$databasePasswordPointer = [IntPtr]::Zero

try {
    $secureAdminPassword = Read-Host 'New administrator password (8-72 UTF-8 bytes)' -AsSecureString
    $adminPasswordPointer = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secureAdminPassword)
    $env:SMARTCANTEEN_BOOTSTRAP_ADMIN_PASSWORD =
        [Runtime.InteropServices.Marshal]::PtrToStringBSTR($adminPasswordPointer)

    $passwordBytes = [System.Text.Encoding]::UTF8.GetByteCount($env:SMARTCANTEEN_BOOTSTRAP_ADMIN_PASSWORD)
    if ($passwordBytes -lt 8 -or $passwordBytes -gt 72) {
        throw 'Administrator password must contain 8 to 72 UTF-8 bytes.'
    }

    $secureDatabasePassword = Read-Host 'PostgreSQL password for postgres' -AsSecureString
    $databasePasswordPointer = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secureDatabasePassword)
    $env:DB_PASSWORD = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($databasePasswordPointer)

    Write-Output 'Provisioning the initial administrator. This command refuses to run if an administrator already exists.'
    Push-Location (Join-Path $PSScriptRoot '..')
    try {
        & '.\mvnw.cmd' spring-boot:run
    }
    finally {
        Pop-Location
    }

    if ($LASTEXITCODE -ne 0) {
        throw "Administrator bootstrap failed with exit code $LASTEXITCODE."
    }
}
finally {
    Remove-Item Env:DB_PASSWORD -ErrorAction SilentlyContinue
    Remove-Item Env:JWT_SECRET -ErrorAction SilentlyContinue
    Remove-Item Env:SMARTCANTEEN_BOOTSTRAP_ADMIN_ENABLED -ErrorAction SilentlyContinue
    Remove-Item Env:SMARTCANTEEN_BOOTSTRAP_ADMIN_NAME -ErrorAction SilentlyContinue
    Remove-Item Env:SMARTCANTEEN_BOOTSTRAP_ADMIN_EMAIL -ErrorAction SilentlyContinue
    Remove-Item Env:SMARTCANTEEN_BOOTSTRAP_ADMIN_PASSWORD -ErrorAction SilentlyContinue
    Remove-Item Env:SPRING_MAIN_WEB_APPLICATION_TYPE -ErrorAction SilentlyContinue

    if ($adminPasswordPointer -ne [IntPtr]::Zero) {
        [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($adminPasswordPointer)
    }
    if ($databasePasswordPointer -ne [IntPtr]::Zero) {
        [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($databasePasswordPointer)
    }
    if ($secureAdminPassword) {
        $secureAdminPassword.Dispose()
    }
    if ($secureDatabasePassword) {
        $secureDatabasePassword.Dispose()
    }
    [Array]::Clear($jwtSecretBytes, 0, $jwtSecretBytes.Length)
    $randomNumberGenerator.Dispose()
}
