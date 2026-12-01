# tools/release.ps1 — Create GitHub release, upload APK, rewrite update.json
# Usage: .\tools\release.ps1 -Notes "first real release" [-ApkPath app/build/outputs/apk/release/app-release.apk]
#
# What it does:
# 1. Reads versionCode/versionName from app/build.gradle.kts
# 2. Builds release APK (defaults to app-release.apk if exists, else app-debug.apk)
# 3. Creates GitHub release tag v<versionName> with provided notes
# 4. Uploads APK as release asset
# 5. Rewrites update.json: apkUrl = release asset browser_download_url, version fields, changelog prepend
# 6. Commits and pushes update.json to origin/main
#
# Prerequisites: gh CLI authenticated, git remote origin set, working tree clean

param(
    [Parameter(Mandatory=$true)]
    [string]$Notes,
    [string]$ApkPath = ""
)

$ErrorActionPreference = "Stop"

# Read version from build.gradle.kts
$buildGradle = Get-Content "app/build.gradle.kts" -Raw
$versionCodeMatch = $buildGradle | Select-String 'versionCode\s*=\s*(\d+)'
$versionNameMatch = $buildGradle | Select-String 'versionName\s*=\s*"([^"]+)"'

if (-not $versionCodeMatch -or -not $versionNameMatch) {
    Write-Error "Could not parse versionCode/versionName from app/build.gradle.kts"
    exit 1
}

$versionCode = $versionCodeMatch.Matches.Groups[1].Value
$versionName = $versionNameMatch.Matches.Groups[1].Value
$tag = "v$versionName"

Write-Host "Release: $tag (versionCode=$versionCode)"

# Determine APK path
if ([string]::IsNullOrEmpty($ApkPath)) {
    $releaseApk = "app/build/outputs/apk/release/app-release.apk"
    $debugApk = "app/build/outputs/apk/debug/app-debug.apk"
    if (Test-Path $releaseApk) {
        $ApkPath = $releaseApk
    } elseif (Test-Path $debugApk) {
        $ApkPath = $debugApk
        Write-Host "WARNING: Using debug APK at $debugApk"
    } else {
        Write-Error "No APK found. Build first or specify -ApkPath"
        exit 1
    }
}

if (-not (Test-Path $ApkPath)) {
    Write-Error "APK not found at: $ApkPath"
    exit 1
}

Write-Host "APK: $ApkPath"

# Check if tag already exists
$existingTag = gh api repos/petrsidann/bingwa-score-android/tags --jq ".[].name" 2>$null | Select-String "^$tag$"
if ($existingTag) {
    Write-Error "Tag $tag already exists. Delete it first or bump version."
    exit 1
}

# Create release
Write-Host "Creating release $tag..."
$releaseOutput = gh release create $tag $ApkPath --notes $Notes --title "$tag" 2>&1
Write-Host "Release created: $releaseOutput"

# Get the asset URL from the release
$releaseJson = gh release view $tag --json assets --jq '.assets[0].browser_download_url'
if ([string]::IsNullOrEmpty($releaseJson)) {
    Write-Error "Could not get asset URL from release"
    exit 1
}

$apkUrl = $releaseJson.Trim('"')
Write-Host "APK URL: $apkUrl"

# Parse existing update.json or create new
$updateJsonPath = "update.json"
if (Test-Path $updateJsonPath) {
    $updateJson = Get-Content $updateJsonPath -Raw | ConvertFrom-Json
} else {
    $updateJson = @{
        versionCode = 0
        versionName = ""
        apkUrl = ""
        minApi = 24
        changelog = @()
    }
}

# Update fields
$updateJson.versionCode = [int]$versionCode
$updateJson.versionName = $versionName
$updateJson.apkUrl = $apkUrl

# Prepend changelog
$newLogEntry = "$tag - $Notes"
if ($updateJson.changelog -is [array]) {
    $updateJson.changelog = , $newLogEntry + $updateJson.changelog
} else {
    $updateJson.changelog = @($newLogEntry)
}

# Write update.json
$updateJson | ConvertTo-Json -Depth 10 | Set-Content $updateJsonPath
Write-Host "Updated $updateJsonPath"

# Commit and push
git add $updateJsonPath
git commit -m "release: update manifest for $tag"
git push origin HEAD:main

Write-Host "Done. Release $tag is live."
Write-Host "Verify: gh release view $tag"
