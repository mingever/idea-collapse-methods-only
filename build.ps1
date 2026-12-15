param(
    [string]$IdeaHome = 'D:\install\IntelliJ IDEA 2026.1.4'
)

$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.IO.Compression.FileSystem

$projectDir = $PSScriptRoot
$javaSourceDir = Join-Path $projectDir 'src\main\java'
$pluginXml = Join-Path $projectDir 'src\main\resources\META-INF\plugin.xml'
$buildDir = [System.IO.Path]::GetFullPath((Join-Path $projectDir 'build'))
$classesDir = Join-Path $buildDir 'classes'
$stageDir = Join-Path $buildDir 'plugin'
$distDir = Join-Path $projectDir 'dist'
$pluginJarName = 'collapse-methods-only-1.0.4.jar'
$pluginZipName = 'collapse-methods-only-1.0.4.zip'

$jbrDir = Join-Path $IdeaHome 'jbr'
$javac = Join-Path $jbrDir 'bin\javac.exe'
$jbrJava = Join-Path $jbrDir 'bin\java.exe'
if (-not (Test-Path -LiteralPath $javac)) {
    throw "javac.exe not found: $javac"
}
if (-not (Test-Path -LiteralPath $jbrJava)) {
    throw "java.exe not found: $jbrJava"
}
if (-not (Test-Path -LiteralPath $pluginXml)) {
    throw "plugin.xml not found: $pluginXml"
}
$null = [xml](Get-Content -LiteralPath $pluginXml -Raw -Encoding UTF8)

$classPathJars = @(
    (Join-Path $IdeaHome 'lib\app.jar'),
    (Join-Path $IdeaHome 'lib\intellij.platform.core.jar'),
    (Join-Path $IdeaHome 'lib\intellij.platform.core.ui.jar'),
    (Join-Path $IdeaHome 'lib\intellij.platform.ide.core.jar'),
    (Join-Path $IdeaHome 'lib\intellij.platform.lang.impl.jar'),
    (Join-Path $IdeaHome 'lib\intellij.platform.ide.impl.jar'),
    (Join-Path $IdeaHome 'lib\util-8.jar'),
    (Join-Path $IdeaHome 'lib\util.jar'),
    (Join-Path $IdeaHome 'lib\util_rt.jar'),
    (Join-Path $IdeaHome 'lib\annotations.jar'),
    (Join-Path $IdeaHome 'plugins\java\lib\java-impl.jar')
)
foreach ($jar in $classPathJars) {
    if (-not (Test-Path -LiteralPath $jar)) {
        throw "Required IntelliJ jar not found: $jar"
    }
}

if (Test-Path -LiteralPath $buildDir) {
    $resolvedBuild = (Resolve-Path -LiteralPath $buildDir).Path
    if (-not [string]::Equals($resolvedBuild, $buildDir, [System.StringComparison]::OrdinalIgnoreCase)) {
        throw "Unexpected build directory: $resolvedBuild"
    }
    Remove-Item -LiteralPath $resolvedBuild -Recurse -Force
}
New-Item -ItemType Directory -Path $classesDir -Force | Out-Null
New-Item -ItemType Directory -Path (Join-Path $classesDir 'META-INF') -Force | Out-Null
New-Item -ItemType Directory -Path $distDir -Force | Out-Null

$sources = @(Get-ChildItem -LiteralPath $javaSourceDir -Recurse -Filter '*.java' -File | ForEach-Object { $_.FullName })
if ($sources.Count -eq 0) {
    throw "No Java sources found under $javaSourceDir"
}

$previousJavaHome = $env:JAVA_HOME
$env:JAVA_HOME = $jbrDir
try {
    $javacArgs = @('--release', '21', '-encoding', 'UTF-8', '-classpath', ($classPathJars -join ';'), '-d', $classesDir) + $sources
    & $javac $javacArgs
    if ($LASTEXITCODE -ne 0) {
        throw "javac failed with exit code $LASTEXITCODE"
    }
} finally {
    $env:JAVA_HOME = $previousJavaHome
}

Copy-Item -LiteralPath $pluginXml -Destination (Join-Path $classesDir 'META-INF\plugin.xml') -Force
$manifestPath = Join-Path $classesDir 'META-INF\MANIFEST.MF'
$manifest = @('Manifest-Version: 1.0', 'Created-By: local plugin build') -join "`r`n"
[System.IO.File]::WriteAllText($manifestPath, $manifest + "`r`n", (New-Object System.Text.UTF8Encoding($false)))

$pluginJar = Join-Path $distDir $pluginJarName
if (Test-Path -LiteralPath $pluginJar) {
    Remove-Item -LiteralPath $pluginJar -Force
}
[System.IO.Compression.ZipFile]::CreateFromDirectory(
    $classesDir,
    $pluginJar,
    [System.IO.Compression.CompressionLevel]::Optimal,
    $false
)

$pluginRootName = 'collapse-methods-only'
$pluginStageDir = Join-Path $stageDir $pluginRootName
New-Item -ItemType Directory -Path (Join-Path $pluginStageDir 'lib') -Force | Out-Null
Copy-Item -LiteralPath $pluginJar -Destination (Join-Path $pluginStageDir ('lib\' + $pluginJarName)) -Force

$pluginZip = Join-Path $distDir $pluginZipName
if (Test-Path -LiteralPath $pluginZip) {
    Remove-Item -LiteralPath $pluginZip -Force
}
$packageTool = Join-Path $projectDir 'tools\PackagePlugin.java'
if (-not (Test-Path -LiteralPath $packageTool)) {
    throw "Plugin packaging tool not found: $packageTool"
}
& $jbrJava $packageTool $stageDir $pluginZip
if ($LASTEXITCODE -ne 0) {
    throw "Plugin packaging failed with exit code $LASTEXITCODE"
}

Write-Host "Plugin jar: $pluginJar"
Write-Host "Plugin zip: $pluginZip"
