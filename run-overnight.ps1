$ErrorActionPreference = "Stop"
Set-Location "C:\Users\User\Desktop\bingwa-score-android"

# Fetch latest
git fetch origin

# Check for open PRs with red CI
$openPrs = gh pr list --state open --json number,headRefName
foreach ($pr in ($openPrs | ConvertFrom-Json)) {
    $checks = gh pr checks $pr.number --json conclusion --jq '.[] | select(.conclusion == "failure")'
    if ($checks) {
        Write-Host "PR #$($pr.number) has red checks — summoning ci-medic"
        gh issue comment $pr.number --body "@bingwa-daemon fix-ci"
    }
}

# Log what happened
$log = @{
    timestamp = Get-Date -Format "yyyy-MM-dd HH:mm:ss"
    open_prs = ($openPrs | ConvertFrom-Json).Count
    action = "ci-medic summoned for red PRs"
} | ConvertTo-Json

Add-Content -Path "docs/overnight/LOG.md" -Value $log
