# Converts exam CSV (UTF-8, semicolon) to import/ folder for ChitaiGorod app.
# Run from project root:
#   powershell -ExecutionPolicy Bypass -File scripts\convert-import.ps1 -SourceDir "path\to\csv"

param(
    [Parameter(Mandatory = $false)]
    [string]$SourceDir = "",
    [string]$TargetDir = "import",
    [string]$MappingFile = "scripts\import-mapping.json"
)

$ErrorActionPreference = "Stop"
$scriptDir = $PSScriptRoot
if ([string]::IsNullOrWhiteSpace($scriptDir)) {
    $scriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
}
$projectRoot = Split-Path -Parent $scriptDir
Set-Location $projectRoot

if ([string]::IsNullOrWhiteSpace($SourceDir)) {
    $candidates = @(
        (Join-Path $projectRoot "source-import"),
        (Join-Path $projectRoot "2026")
    )
    foreach ($candidate in $candidates) {
        if (Test-Path $candidate) {
            $found = Get-ChildItem -Path $candidate -Filter "*.csv" -Recurse -File -ErrorAction SilentlyContinue | Select-Object -First 1
            if ($null -ne $found) {
                $SourceDir = $found.Directory.FullName
                break
            }
        }
    }
}

$sourcePath = if ([System.IO.Path]::IsPathRooted($SourceDir)) { $SourceDir } else { Join-Path $projectRoot $SourceDir }
$targetPath = Join-Path $projectRoot $TargetDir
$mappingPath = Join-Path $projectRoot $MappingFile

if (-not (Test-Path $sourcePath)) {
    Write-Host "ERROR: source folder not found: $sourcePath"
    Write-Host "Usage: convert.cmd -SourceDir `"path\to\folder_with_csv`""
    exit 1
}

if (-not (Test-Path $mappingPath)) {
    Write-Host "ERROR: mapping file not found: $mappingPath"
    exit 1
}

New-Item -ItemType Directory -Force -Path $targetPath | Out-Null

$json = Get-Content $mappingPath -Raw -Encoding UTF8 | ConvertFrom-Json

$mapping = @{
    filePatterns = @{ products = @(); users = @() }
    columns      = @{ products = @{}; users = @{} }
    roleAliases  = @{}
}

$json.filePatterns.PSObject.Properties | ForEach-Object {
    $mapping.filePatterns[$_.Name] = @($_.Value)
}
$json.columns.PSObject.Properties | ForEach-Object {
    $entity = $_.Name
    $mapping.columns[$entity] = @{}
    $_.Value.PSObject.Properties | ForEach-Object {
        $mapping.columns[$entity][$_.Name] = @($_.Value)
    }
}
$json.roleAliases.PSObject.Properties | ForEach-Object {
    $mapping.roleAliases[$_.Name.ToLower()] = $_.Value
}

function Normalize-Header {
    param([string]$text)
    if ([string]::IsNullOrWhiteSpace($text)) { return "" }
    $t = $text.Trim()
    if ($t.Length -gt 0 -and [int][char]$t[0] -eq 0xFEFF) { $t = $t.Substring(1) }
    return $t.ToLower()
}

function Read-CsvUtf8 {
    param([string]$filePath)
    return Import-Csv -Path $filePath -Delimiter ";" -Encoding UTF8
}

function Find-ColumnName {
    param(
        [object]$row,
        [string[]]$aliases
    )
    $props = $row.PSObject.Properties.Name
    foreach ($alias in $aliases) {
        $a = $alias.ToLower()
        foreach ($prop in $props) {
            $p = Normalize-Header $prop
            if ($p -eq $a) { return $prop }
            if ($p.Contains($a)) { return $prop }
        }
    }
    return $null
}

function Get-CellValue {
    param(
        [object]$row,
        [string]$columnName
    )
    if ([string]::IsNullOrWhiteSpace($columnName)) { return "" }
    $val = $row.$columnName
    if ($null -eq $val) { return "" }
    return ([string]$val).Trim()
}

function Escape-CsvField {
    param([string]$value)
    if ($null -eq $value) { $value = "" }
    $value = $value -replace '"', '""'
    if ($value.Contains(";") -or $value.Contains('"') -or $value.Contains([char]10)) {
        return '"' + $value + '"'
    }
    return $value
}

function Write-CsvFile {
    param(
        [string]$path,
        [string]$headerLine,
        [string[]]$dataLines
    )
    $utf8Bom = New-Object System.Text.UTF8Encoding $true
    $lines = New-Object System.Collections.Generic.List[string]
    $lines.Add($headerLine)
    foreach ($line in $dataLines) {
        $lines.Add($line)
    }
    [System.IO.File]::WriteAllLines($path, $lines, $utf8Bom)
}

function Detect-FileKind {
    param(
        [string]$fileName,
        [object]$firstRow
    )
    $lower = $fileName.ToLower()
    foreach ($pattern in $mapping.filePatterns.products) {
        if ($lower.Contains($pattern.ToLower())) { return "products" }
    }
    foreach ($pattern in $mapping.filePatterns.users) {
        if ($lower.Contains($pattern.ToLower())) { return "users" }
    }
    $nameCol = Find-ColumnName -row $firstRow -aliases $mapping.columns.products.name
    $loginCol = Find-ColumnName -row $firstRow -aliases $mapping.columns.users.login
    if ($null -ne $loginCol) { return "users" }
    if ($null -ne $nameCol) { return "products" }
    return "unknown"
}

function Normalize-Role {
    param([string]$role)
    if ([string]::IsNullOrWhiteSpace($role)) { return "CLIENT" }
    $key = $role.Trim().ToLower()
    if ($mapping.roleAliases.ContainsKey($key)) {
        return $mapping.roleAliases[$key]
    }
    $upper = $role.Trim().ToUpper()
    if ($upper -in @("ADMIN", "MANAGER", "CLIENT", "GUEST")) { return $upper }
    return "CLIENT"
}

function Normalize-Number {
    param([string]$text)
    if ([string]::IsNullOrWhiteSpace($text)) { return "0" }
    $t = $text.Trim().Replace(",", ".").Replace(" ", "")
    $t = $t -replace "[^0-9.]", ""
    if ([string]::IsNullOrWhiteSpace($t)) { return "0" }
    return $t
}

function Normalize-Unit {
    param([string]$text)
    if ([string]::IsNullOrWhiteSpace($text)) { return "шт" }
    return $text.Trim().TrimEnd(".")
}

function Normalize-Photo {
    param([string]$text)
    if ([string]::IsNullOrWhiteSpace($text)) { return "" }
    $t = $text.Trim()
    if ($t.StartsWith("/")) { return $t }
    if ($t -match "\.(jpg|jpeg|png|gif|webp)$") {
        return "/images/products/" + $t
    }
    return $t
}

Write-Host "Source: $sourcePath"
Write-Host "Target: $targetPath"
Write-Host ""

$productFiles = @()
$userFiles = @()
$allCsv = Get-ChildItem -Path $sourcePath -Filter "*.csv" -File

foreach ($file in $allCsv) {
    $rows = Read-CsvUtf8 -filePath $file.FullName
    if ($rows.Count -eq 0) {
        Write-Host "Skip (empty): $($file.Name)"
        continue
    }
    $kind = Detect-FileKind -fileName $file.Name -firstRow $rows[0]
    Write-Host "$($file.Name) -> $kind"
    if ($kind -eq "products") {
        $productFiles += @{ File = $file; Rows = $rows }
    }
    elseif ($kind -eq "users") {
        $userFiles += @{ File = $file; Rows = $rows }
    }
    else {
        Write-Host "  Unknown type. Edit scripts\import-mapping.json (filePatterns / columns)."
    }
}

$categories = New-Object System.Collections.Generic.HashSet[string]
$manufacturers = New-Object System.Collections.Generic.HashSet[string]
$suppliers = New-Object System.Collections.Generic.HashSet[string]
$productLines = New-Object System.Collections.Generic.List[string]

foreach ($bundle in $productFiles) {
    $rows = $bundle.Rows
    $sample = $rows[0]
    $colMap = @{}
    foreach ($field in $mapping.columns.products.Keys) {
        $colMap[$field] = Find-ColumnName -row $sample -aliases $mapping.columns.products[$field]
    }

    foreach ($row in $rows) {
        $name = Get-CellValue -row $row -columnName $colMap["name"]
        if ([string]::IsNullOrWhiteSpace($name)) { continue }

        $description = Get-CellValue -row $row -columnName $colMap["description"]
        $price = Normalize-Number (Get-CellValue -row $row -columnName $colMap["price"])
        $unit = Normalize-Unit (Get-CellValue -row $row -columnName $colMap["unit"])
        $qtyText = Get-CellValue -row $row -columnName $colMap["quantityInStock"]
        $qty = 0
        if (-not [string]::IsNullOrWhiteSpace($qtyText)) {
            $qtyParsed = 0
            [void][int]::TryParse(($qtyText -replace "[^0-9]", ""), [ref]$qtyParsed)
            $qty = $qtyParsed
        }
        $discount = Normalize-Number (Get-CellValue -row $row -columnName $colMap["discountPercentage"])
        $category = Get-CellValue -row $row -columnName $colMap["categoryName"]
        $manufacturer = Get-CellValue -row $row -columnName $colMap["manufacturerName"]
        $supplier = Get-CellValue -row $row -columnName $colMap["supplierName"]
        $photo = Normalize-Photo (Get-CellValue -row $row -columnName $colMap["photoPath"])

        if (-not [string]::IsNullOrWhiteSpace($category)) { [void]$categories.Add($category) }
        if (-not [string]::IsNullOrWhiteSpace($manufacturer)) { [void]$manufacturers.Add($manufacturer) }
        if (-not [string]::IsNullOrWhiteSpace($supplier)) { [void]$suppliers.Add($supplier) }

        $line = @(
            (Escape-CsvField $photo)
            (Escape-CsvField $name)
            (Escape-CsvField $description)
            $price
            (Escape-CsvField $unit)
            $qty
            $discount
            (Escape-CsvField $category)
            (Escape-CsvField $manufacturer)
            (Escape-CsvField $supplier)
        ) -join ";"
        $productLines.Add($line)
    }
}

$userLines = New-Object System.Collections.Generic.List[string]
foreach ($bundle in $userFiles) {
    $rows = $bundle.Rows
    $sample = $rows[0]
    $colMap = @{}
    foreach ($field in $mapping.columns.users.Keys) {
        $colMap[$field] = Find-ColumnName -row $sample -aliases $mapping.columns.users[$field]
    }
    foreach ($row in $rows) {
        $login = Get-CellValue -row $row -columnName $colMap["login"]
        if ([string]::IsNullOrWhiteSpace($login)) { continue }
        $password = Get-CellValue -row $row -columnName $colMap["password"]
        $fullName = Get-CellValue -row $row -columnName $colMap["fullName"]
        $role = Normalize-Role (Get-CellValue -row $row -columnName $colMap["roleName"])
        if ([string]::IsNullOrWhiteSpace($password)) { $password = "123456" }
        if ([string]::IsNullOrWhiteSpace($fullName)) { $fullName = $login }
        $line = @(
            (Escape-CsvField $login)
            (Escape-CsvField $password)
            (Escape-CsvField $fullName)
            $role
        ) -join ";"
        $userLines.Add($line)
    }
}

$rolesHeader = "roleName"
$rolesLines = @("GUEST", "CLIENT", "MANAGER", "ADMIN")
$catHeader = "name"
$catLines = $categories | Sort-Object | ForEach-Object { Escape-CsvField $_ }
$manHeader = "name"
$manLines = $manufacturers | Sort-Object | ForEach-Object { Escape-CsvField $_ }
$supHeader = "name"
$supLines = $suppliers | Sort-Object | ForEach-Object { Escape-CsvField $_ }
$prodHeader = "photoPath;name;description;price;unit;quantityInStock;discountPercentage;categoryName;manufacturerName;supplierName"
$userHeader = "login;password;fullName;roleName"

Write-CsvFile -path (Join-Path $targetPath "roles.csv") -headerLine $rolesHeader -dataLines $rolesLines
Write-CsvFile -path (Join-Path $targetPath "categories.csv") -headerLine $catHeader -dataLines $catLines
Write-CsvFile -path (Join-Path $targetPath "manufacturers.csv") -headerLine $manHeader -dataLines $manLines
Write-CsvFile -path (Join-Path $targetPath "suppliers.csv") -headerLine $supHeader -dataLines $supLines
Write-CsvFile -path (Join-Path $targetPath "products.csv") -headerLine $prodHeader -dataLines $productLines
Write-CsvFile -path (Join-Path $targetPath "users.csv") -headerLine $userHeader -dataLines $userLines

Write-Host ""
Write-Host "Done: $targetPath"
Write-Host "  products: $($productLines.Count)"
Write-Host "  users:    $($userLines.Count)"
Write-Host ""
Write-Host "Next: delete data\ folder, then run run.cmd"
