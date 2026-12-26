<#
    File: build.ps1
    Build script for the Logic Circuit Simulator (no Maven/Gradle needed).

    Usage (from the project folder, in PowerShell):
        .\build.ps1            -> compile + run unit tests (same as "test")
        .\build.ps1 compile    -> compile application code only
        .\build.ps1 test       -> compile application + tests, run all JUnit tests
        .\build.ps1 run        -> compile and start the application
        .\build.ps1 jar        -> compile, test, and build build\LogicCircuitSimulator.jar
        .\build.ps1 clean      -> delete the build folder
        .\build.ps1 libs       -> download the library of the assistant (65 MB, needed once, before compiling)
        .\build.ps1 tasks      -> give the assistant 14 tasks with the real Claude (needs a key and costs money; asks first)

    Code is compiled with --release 8, so the result runs on Java 8 or newer.
    The JDK used is the one in $env:JAVA_HOME; set $env:CIRCUITSIM_JDK to use another one.
#>
param(
    [ValidateSet("compile", "test", "run", "jar", "clean", "libs", "tasks")]
    [string]$Task = "test"
)

$ErrorActionPreference = "Stop"
Set-Location $PSScriptRoot

# ---------------------------------------------------------------- settings
$Jdk = $env:CIRCUITSIM_JDK
if (-not $Jdk) { $Jdk = $env:JAVA_HOME }
if (-not $Jdk) { throw "Set JAVA_HOME or CIRCUITSIM_JDK to the folder of a JDK." }
$Javac = Join-Path $Jdk "bin\javac.exe"
$Java  = Join-Path $Jdk "bin\java.exe"
$JarTool = Join-Path $Jdk "bin\jar.exe"
if (-not (Test-Path $Javac)) {
    throw "No JDK found at '$Jdk'. Install one or set `$env:CIRCUITSIM_JDK to its folder."
}

$MainClass   = "circuitsim.Main"
$JarName     = "LogicCircuitSimulator.jar"
$ClassesDir  = "build\classes"
$TestClsDir  = "build\test-classes"
$AiDir       = "lib\assistant"                 # the Claude library; not in git because it is large
$AiList      = "lib\assistant-files.txt"       # its files, with their SHA-256 sums
$LibCp       = "lib\*;$AiDir\*"
# -Xlint:all shows every warning, except: "options" (Java 8 target is old), "serial" (fields typed as
# List/Map in Serializable classes; the real objects are ArrayList/LinkedHashMap, which are serializable) and
# "this-escape" (Component passes 'this' to its Pins in the constructor, which is safe here), and "classfile"
# and "path" (only about the files of the library).
$JavacFlags  = @("--release", "8", "-encoding", "UTF-8", "-Xlint:all", "-Xlint:-options", "-Xlint:-serial",
                 "-Xlint:-this-escape", "-Xlint:-classfile", "-Xlint:-path")

# ---------------------------------------------------------------- helpers
function Get-JavaFiles([string]$Root) {
    # Relative paths with forward slashes: safe for javac argument files.
    Get-ChildItem -Path $Root -Recurse -Filter *.java |
        ForEach-Object { (Resolve-Path -Relative $_.FullName).Replace("\", "/").TrimStart(".", "/") }
}

function Invoke-Javac([string[]]$Files, [string]$OutDir, [string]$ClassPath) {
    New-Item -ItemType Directory -Force -Path $OutDir | Out-Null
    $argFile = "build\javac-args.txt"
    $Files | Set-Content -Encoding ASCII $argFile
    & $Javac @JavacFlags -d $OutDir -cp $ClassPath "@$argFile"
    if ($LASTEXITCODE -ne 0) { throw "Compilation failed." }
}

function Get-AiFiles {
    # The lines of the list as objects: Sum, Path (on Maven Central) and File (in lib\assistant).
    Get-Content $AiList | Where-Object { $_ -and -not $_.StartsWith("#") } | ForEach-Object {
        $sum, $path = $_.Split(" ")
        [pscustomobject]@{ Sum = $sum; Path = $path; File = Join-Path $AiDir (Split-Path $path -Leaf) }
    }
}

function Invoke-Libs {
    Write-Host "== Getting the library of the assistant" -ForegroundColor Cyan
    New-Item -ItemType Directory -Force -Path $AiDir | Out-Null
    [Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12
    $client = New-Object Net.WebClient
    foreach ($item in Get-AiFiles) {
        if ((Test-Path $item.File) -and (Get-FileHash $item.File).Hash -eq $item.Sum) { continue }
        Write-Host "   $(Split-Path $item.File -Leaf)"
        $part = Join-Path $PSScriptRoot "$($item.File).part"       # a stopped download never looks finished
        $client.DownloadFile("https://repo1.maven.org/maven2/$($item.Path)", $part)
        if ((Get-FileHash $part).Hash -ne $item.Sum) {
            Remove-Item $part
            throw "The file $($item.Path) is not the expected one."
        }
        Move-Item -Force $part $item.File
    }
    Write-Host "The library is complete." -ForegroundColor Green
}

function Invoke-Compile {
    foreach ($item in Get-AiFiles) {
        if (-not (Test-Path $item.File)) { throw "The library is missing. Run once: .\build.ps1 libs" }
    }
    Write-Host "== Compiling application (Java 8 target)" -ForegroundColor Cyan
    New-Item -ItemType Directory -Force -Path "build" | Out-Null
    Invoke-Javac (Get-JavaFiles "src") $ClassesDir $LibCp
    # The example circuits travel with the program, so the Examples menu also works from the jar.
    Copy-Item "examples\*.circ" $ClassesDir
}

function Invoke-CompileTests {
    Invoke-Compile
    Write-Host "== Compiling tests" -ForegroundColor Cyan
    Invoke-Javac (Get-JavaFiles "test") $TestClsDir "$ClassesDir;$LibCp"
}

function Invoke-Test {
    Invoke-CompileTests
    $testFiles = @(Get-JavaFiles "test")

    # Test classes = files named *Test.java, turned into class names (circuitsim.MainTest).
    # @(...) keeps it a list even with a single test class (otherwise PowerShell splats the letters).
    $testClasses = @($testFiles | Where-Object { $_ -like "*Test.java" } |
        ForEach-Object { $_.Substring(5).Replace(".java", "").Replace("/", ".") })
    Write-Host "== Running tests: $($testClasses -join ', ')" -ForegroundColor Cyan
    & $Java -cp "$ClassesDir;$TestClsDir;$LibCp" org.junit.runner.JUnitCore @testClasses
    if ($LASTEXITCODE -ne 0) { throw "Some tests failed." }
}

function Invoke-Jar {
    Invoke-Test
    Write-Host "== Building build\$JarName" -ForegroundColor Cyan
    $manifest = "build\MANIFEST.MF"
    $lines = @("Main-Class: $MainClass", "Class-Path: .")
    # The library stays outside the jar, in the folder "assistant" next to it. Without that folder the program works,
    # but the assistant does not. A line that starts with a space continues the line before it.
    New-Item -ItemType Directory -Force -Path "build\assistant" | Out-Null
    foreach ($item in Get-AiFiles) {
        $lines += "  assistant/$(Split-Path $item.File -Leaf)"
        Copy-Item $item.File "build\assistant"
    }
    $lines | Set-Content -Encoding ASCII $manifest
    # The jar holds the compiled classes, the source code, the tests, the examples and the documentation.
    & $JarTool --create --file "build\$JarName" --manifest $manifest -C $ClassesDir . src test examples build.ps1 `
        "docs\Logic Circuit Simulator.docx" "docs\class-diagram.drawio"
    if ($LASTEXITCODE -ne 0) { throw "Jar creation failed." }
    Write-Host "Created build\$JarName" -ForegroundColor Green
}

# ---------------------------------------------------------------- tasks
switch ($Task) {
    "clean"   { if (Test-Path "build") { Remove-Item -Recurse -Force "build" }; Write-Host "Cleaned." }
    "compile" { Invoke-Compile }
    "test"    { Invoke-Test }
    "run"     { Invoke-Compile; & $Java -cp "$ClassesDir;$LibCp" $MainClass }
    "jar"     { Invoke-Jar }
    "libs"    { Invoke-Libs }
    "tasks"   { Invoke-CompileTests; & $Java -cp "$ClassesDir;$TestClsDir;$LibCp" circuitsim.assistant.TaskRunner }
}
