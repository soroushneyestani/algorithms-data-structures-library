[CmdletBinding()]
param()

$ErrorActionPreference = 'Stop'
$PSNativeCommandUseErrorActionPreference = $false
Set-StrictMode -Version Latest

$root = Split-Path -Parent $PSScriptRoot
$isWindowsHost = [Environment]::OSVersion.Platform -eq 'Win32NT'
$extension = if ($isWindowsHost) { '.exe' } else { '' }
$java = if ($env:JAVA_HOME) { Join-Path $env:JAVA_HOME "bin/java$extension" } else { 'java' }
$javac = if ($env:JAVA_HOME) { Join-Path $env:JAVA_HOME "bin/javac$extension" } else { 'javac' }
$mavenBinary = if ($isWindowsHost) { 'mvn.cmd' } else { 'mvn' }
$maven = if ($env:MAVEN_HOME) { Join-Path $env:MAVEN_HOME "bin/$mavenBinary" } else { $mavenBinary }
$python = if ($isWindowsHost) { 'python' } else { 'python3' }

Push-Location -LiteralPath $root
try {
    & $python -B scripts/check_format.py
    if ($LASTEXITCODE -ne 0) { throw 'Source formatting failed.' }
    & $maven --version
    if ($LASTEXITCODE -ne 0) { throw 'Maven and Java 21 are required.' }
    $cache = Join-Path $root 'bin/maven-repository'
    $build = Join-Path (Resolve-Path -LiteralPath $root).Path 'target'
    if (Test-Path -LiteralPath $build) {
        $item = Get-Item -LiteralPath $build -Force
        if ($item.FullName -ne $build -or ($item.Attributes -band [IO.FileAttributes]::ReparsePoint)) {
            throw 'The Maven build directory must resolve to the repository-local target directory.'
        }
    }
    & $maven -B -ntp "-Dmaven.repo.local=$cache" clean verify
    if ($LASTEXITCODE -ne 0) { throw 'Java compilation, static analysis or tests failed.' }
    $jar = Join-Path $root 'target/algorithms-library-0.1.0.jar'
    $classes = Join-Path $root 'target/example-benchmark-classes'
    New-Item -ItemType Directory -Force -Path $classes | Out-Null
    $sources = @(Get-ChildItem -LiteralPath 'examples', 'benchmarks' -Recurse -File -Filter '*.java' |
        ForEach-Object FullName)
    if ($sources.Count -eq 0) { throw 'Example and benchmark Java sources are missing.' }
    & $javac --release 21 -Xlint:all -Werror -encoding UTF-8 -cp $jar -d $classes @sources
    if ($LASTEXITCODE -ne 0) { throw 'Example or benchmark compilation failed.' }
    $classpath = "$jar$([IO.Path]::PathSeparator)$classes"
    & $java -ea -Xmx256m -cp $classpath dev.algorithms.demo.LibraryExample |
        Tee-Object -FilePath (Join-Path $root 'target/example.txt')
    if ($LASTEXITCODE -ne 0) { throw 'Library example failed.' }
    & $java -ea -Xmx256m -cp $classpath dev.algorithms.bench.LibraryBenchmark --smoke |
        Tee-Object -FilePath (Join-Path $root 'target/benchmark-smoke.txt')
    if ($LASTEXITCODE -ne 0) { throw 'Benchmark smoke execution failed.' }
    Write-Output 'Verified the library JAR, tests, example and benchmark smoke workloads.'
} finally {
    Pop-Location
}
