[CmdletBinding()]
param(
    [switch]$Strict
)

$ErrorActionPreference = 'Stop'

$Root = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path
$SourceRoot = Join-Path $Root 'src/main/java'
$JavaFiles = Get-ChildItem -LiteralPath $SourceRoot -Recurse -Filter '*.java'
$Failures = New-Object System.Collections.Generic.List[object]

function Get-RelativePath {
    param([string]$Path)

    $fullPath = [System.IO.Path]::GetFullPath($Path)
    $rootPath = [System.IO.Path]::GetFullPath($Root)
    return $fullPath.Substring($rootPath.Length).TrimStart('\', '/') -replace '\\', '/'
}

function Test-AllowedPath {
    param(
        [string]$RelativePath,
        [string[]]$AllowedPaths
    )

    foreach ($allowedPath in $AllowedPaths) {
        $normalized = $allowedPath -replace '\\', '/'
        if ($RelativePath -eq $normalized -or $RelativePath.EndsWith('/' + $normalized)) {
            return $true
        }
    }
    return $false
}

function Add-Failure {
    param(
        [string]$Rule,
        [string]$Suggestion,
        [Microsoft.PowerShell.Commands.MatchInfo]$Match
    )

    $relativePath = Get-RelativePath $Match.Path
    $Failures.Add([pscustomobject]@{
        Rule = $Rule
        Suggestion = $Suggestion
        Path = $relativePath
        Line = $Match.LineNumber
        Text = $Match.Line.Trim()
    })
}

function Test-GuardRule {
    param(
        [string]$Rule,
        [string]$Pattern,
        [string[]]$AllowedPaths,
        [string]$Suggestion
    )

    foreach ($match in ($JavaFiles | Select-String -Pattern $Pattern)) {
        $relativePath = Get-RelativePath $match.Path
        if (-not (Test-AllowedPath $relativePath $AllowedPaths)) {
            Add-Failure -Rule $Rule -Suggestion $Suggestion -Match $match
        }
    }
}

Test-GuardRule `
    -Rule 'Direct BuiltInRegistries lookup outside RpgRegistryBridge' `
    -Pattern 'BuiltInRegistries\.(ITEM|ENTITY_TYPE|BLOCK|RECIPE_TYPE)\.' `
    -AllowedPaths @('src/main/java/com/yichede/yichederrpg/platform/RpgRegistryBridge.java') `
    -Suggestion 'Use RpgRegistryBridge for item, block, entity type, and recipe type lookups.'

Test-GuardRule `
    -Rule 'Direct PacketDistributor usage outside RpgNetworkBridge' `
    -Pattern 'PacketDistributor(\.|;)' `
    -AllowedPaths @('src/main/java/com/yichede/yichederrpg/platform/RpgNetworkBridge.java') `
    -Suggestion 'Use RpgNetworkBridge.sendToPlayer/sendToServer/sendToTracking... instead.'

Test-GuardRule `
    -Rule 'Direct SavedData storage access outside RpgSavedDataBridge' `
    -Pattern 'getDataStorage\(' `
    -AllowedPaths @('src/main/java/com/yichede/yichederrpg/platform/RpgSavedDataBridge.java') `
    -Suggestion 'Use RpgSavedDataBridge.overworld(...) to access SavedData.'

Test-GuardRule `
    -Rule 'Direct dimension ResourceKey creation outside RpgPlatform' `
    -Pattern 'ResourceKey\.create\(\s*Registries\.(DIMENSION|DIMENSION_TYPE)' `
    -AllowedPaths @('src/main/java/com/yichede/yichederrpg/platform/RpgPlatform.java') `
    -Suggestion 'Use RpgPlatform.levelKey(...) or RpgPlatform.dimensionTypeKey(...).'

Test-GuardRule `
    -Rule 'Direct custom payload packet send' `
    -Pattern 'ServerboundCustomPayloadPacket' `
    -AllowedPaths @() `
    -Suggestion 'Use RpgNetworkBridge.sendToServer(...) for RPG custom payloads.'

if ($Strict) {
    Test-GuardRule `
        -Rule 'Party storage must not leak into other gameplay modules' `
        -Pattern '\bPartySavedData\b|PartyService\.data\(' `
        -AllowedPaths @('party/PartySavedData.java', 'party/PartyService.java', 'party/PartyAPI.java', 'party/PartyMatchManager.java') `
        -Suggestion 'Use PartyAPI for membership, roster and XP range.'

    foreach ($file in ($JavaFiles | Where-Object { $_.Directory.Name -eq 'compute' })) {
        foreach ($match in (Select-String -LiteralPath $file.FullName -Pattern 'net\.minecraft\.|net\.neoforged\.|com\.geckolib\.|com\.yichede\.yichederrpg\.(?!compute\b)|System\.load(Library)?\(')) {
            Add-Failure -Rule 'Compute must stay independent of game and native runtimes' -Suggestion 'Pass primitive batches to the Java backend.' -Match $match
        }
    }

    Test-GuardRule `
        -Rule 'Direct player attachment access outside RpgPlayerBridge' `
        -Pattern '\.getData\(ModAttachments\.' `
        -AllowedPaths @('src/main/java/com/yichede/yichederrpg/platform/RpgPlayerBridge.java') `
        -Suggestion 'Use RpgPlayerBridge attributes/resources/skills/quests/accessories helpers.'

    Test-GuardRule `
        -Rule 'Direct RPG item data component access outside RpgItemDataBridge' `
        -Pattern '\.(get|getOrDefault|set|remove|has)\(ModDataComponents\.' `
        -AllowedPaths @('src/main/java/com/yichede/yichederrpg/platform/RpgItemDataBridge.java') `
        -Suggestion 'Use RpgItemDataBridge for RPG-owned ItemStack data components.'
}

if ($Failures.Count -gt 0) {
    Write-Host "[FAIL] Upgrade guard scan found $($Failures.Count) violation(s)." -ForegroundColor Red
    Write-Host ""
    foreach ($failure in $Failures) {
        Write-Host "Rule: $($failure.Rule)" -ForegroundColor Yellow
        Write-Host "File: $($failure.Path):$($failure.Line)"
        Write-Host "Code: $($failure.Text)"
        Write-Host "Fix:  $($failure.Suggestion)"
        Write-Host ""
    }
    exit 1
}

$mode = if ($Strict) { 'strict' } else { 'standard' }
Write-Host "[PASS] Upgrade guard scan passed ($mode mode)."
