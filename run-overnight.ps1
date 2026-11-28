$next = "docs/overnight/prompts/next.md"
if (Test-Path $next) {
    Add-Content docs/overnight/LOG.md "$(Get-Date -Format s) START stage"
    qwen -p (Get-Content $next -Raw) --approval-mode auto_edit *>&1 | Tee-Object docs/overnight/last-run.log
    Add-Content docs/overnight/LOG.md "$(Get-Date -Format s) END stage exit=$LASTEXITCODE"
    Remove-Item $next
}
