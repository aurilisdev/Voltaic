$ErrorActionPreference = 'Continue'
$log = 'C:\Users\Bruker\Desktop\Modding 1.21\Voltaic\build_a_err.txt'
$out = 'C:\Users\Bruker\Desktop\Modding 1.21\Voltaic\_errs_full.txt'
$lines = Get-Content $log
$errors = @(); $cur = $null
foreach ($l in $lines) {
    if ($l -match '^(.*\.java):(\d+): Fehler: (.*)$') {
        if ($cur) { $errors += $cur }
        $cur = [pscustomobject]@{ File=$Matches[1]; Line=[int]$Matches[2]; Msg=$Matches[3]; Sym='' }
    } elseif ($cur -and $l -match '^\s+Symbol:\s+(.*)$') {
        if (-not $cur.Sym) { $cur.Sym = $Matches[1].Trim() }
    }
}
if ($cur) { $errors += $cur }
$u = $errors | Group-Object File, Line, Msg | ForEach-Object { $_.Group[0] }
$sb = New-Object System.Text.StringBuilder
[void]$sb.AppendLine("TOTAL: $($u.Count)")
foreach ($g in ($u | Group-Object File | Sort-Object Count -Descending)) {
    $rel = $g.Name -replace '.*\\voltaic\\datagen\\',''
    [void]$sb.AppendLine("")
    [void]$sb.AppendLine("### $rel  ($($g.Count))")
    foreach ($e in ($g.Group | Sort-Object Line)) {
        $m = $e.Msg; if ($m.Length -gt 78) { $m = $m.Substring(0,78) }
        $s = $e.Sym; if ($s.Length -gt 46) { $s = $s.Substring(0,46) }
        [void]$sb.AppendLine(("  L{0,-5} {1}{2}" -f $e.Line, $m, $(if ($s) { "   [$s]" } else { '' })))
    }
}
[System.IO.File]::WriteAllText($out, $sb.ToString(), (New-Object System.Text.UTF8Encoding $false))
"wrote $out  ($(($u | Measure-Object).Count) errors)"
