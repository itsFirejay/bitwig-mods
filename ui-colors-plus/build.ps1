<#
Builds UI Colors Plus into dist\ui-colors-plus-<version>.zip.

  .\build.ps1 -Patchbay 'C:\path\to\BML-0.36.0-dev.17-windows'

Needs JDK 25, Bitwig Studio 6.1.7 and a Patchbay install. Bitwig's files are only read.
#>
param(
    [Parameter(Mandatory)] [string] $Patchbay,
    [string] $Bitwig = 'C:\Program Files\Bitwig Studio',
    [string] $Jdk = $env:JAVA_HOME
)
$ErrorActionPreference = 'Stop'
$Id = 'ui-colors-plus'
$Manifest = Get-Content "$PSScriptRoot\mod.json" -Raw | ConvertFrom-Json
$Version = $Manifest.mod.version
$Bin = if ($Jdk) { "$Jdk\bin\" } else { '' }
$BitwigJar = "$Bitwig\bin\bitwig.jar"; $LibsJar = "$Bitwig\bin\libs.jar"
$Kit = "$Patchbay\modkit"
$Frameworks = @('action-menu-composition-framework', 'preferences-composition-framework') | ForEach-Object { "$Patchbay\mods\$_\helper.jar" }
$Work = "$PSScriptRoot\work"; $Out = "$Work\$Id"; $Dist = "$PSScriptRoot\dist"
$Compile = "$Work\bitwig-compile.jar"

function Check($what) { if ($LASTEXITCODE -ne 0) { throw "Failed: $what" } }
foreach ($f in @($BitwigJar, $LibsJar, "$Kit\bml-api.jar", "$Kit\bml-modkit.jar") + $Frameworks) { if (-not (Test-Path $f)) { throw "Not found: $f" } }

Remove-Item -Recurse -Force "$Work\classes", $Out -ErrorAction SilentlyContinue
New-Item -ItemType Directory -Force "$Work\classes", $Out, $Dist | Out-Null

if (-not (Test-Path $Compile)) { # made once from your own Bitwig; delete it after a Bitwig update
    & "${Bin}java" -jar "$Kit\bml-modkit.jar" compile-jar $BitwigJar $Compile; Check 'compile-jar'
}
$Classpath = (@($Compile, $LibsJar, "$Kit\bml-api.jar") + $Frameworks) -join ';'
$Sources = @(Get-ChildItem "$PSScriptRoot\src" -Recurse -Filter *.java | ForEach-Object FullName)
& "${Bin}javac" --release 21 -proc:none -encoding UTF-8 -implicit:none -cp $Classpath -d "$Work\classes" $Sources; Check 'javac'
& "${Bin}java" -jar "$Kit\bml-modkit.jar" finish "$Work\classes" "$Work\hooks.json" $BitwigJar $LibsJar $Frameworks; Check 'finish'
& "${Bin}jar" --create --file "$Out\helper.jar" -C "$Work\classes" .; Check 'jar'

# mod.json is the finished manifest: when you add or change a hook, copy it over from work\hooks.json
Copy-Item "$PSScriptRoot\mod.json", "$PSScriptRoot\build.json", "$PSScriptRoot\README.md", "$PSScriptRoot\LICENSE", "$PSScriptRoot\CHANGELOG.md" $Out
Copy-Item "$PSScriptRoot\package\*" $Out -Recurse
Copy-Item "$PSScriptRoot\src" $Out -Recurse
if (Test-Path "$PSScriptRoot\images\*") { Copy-Item "$PSScriptRoot\images" $Out -Recurse }

$Zip = "$Dist\$Id-$Version.zip"
Remove-Item $Zip -ErrorAction SilentlyContinue
& "${Bin}jar" --create --file $Zip --no-manifest -C $Work $Id; Check 'zip'
Write-Host "Built $Zip"
