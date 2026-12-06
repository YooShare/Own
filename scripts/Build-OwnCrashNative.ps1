# Build Own's sole first-party JNI library on Windows with the Android NDK.
param([string]$NdkRoot)
$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path $PSScriptRoot -Parent
$buildTemp = Join-Path $projectRoot '.dev-tools/temp/own-crash-native'
New-Item -ItemType Directory -Path $buildTemp -Force | Out-Null
$env:TEMP = $buildTemp
$env:TMP = $buildTemp
if (-not $NdkRoot) {
    $NdkRoot = Join-Path $projectRoot '.dev-tools/android-sdk/ndk/28.2.13676358'
}
$toolchain = Join-Path (Resolve-Path -LiteralPath $NdkRoot).Path 'toolchains/llvm/prebuilt/windows-x86_64'
$clang = Join-Path $toolchain 'bin/clang.exe'
$readelf = Join-Path $toolchain 'bin/llvm-readelf.exe'
$strip = Join-Path $toolchain 'bin/llvm-strip.exe'
$source = Join-Path $projectRoot 'app/src/main/cpp/own_crash.c'
$output = Join-Path $projectRoot 'app/src/main/jniLibs/arm64-v8a/libown_crash.so'
foreach ($required in @($clang, $readelf, $strip, $source)) {
    if (-not (Test-Path -LiteralPath $required -PathType Leaf)) { throw "Required file missing: $required" }
}
& $clang --target=aarch64-linux-android27 ('--sysroot=' + (Join-Path $toolchain 'sysroot')) `
    -shared -fPIC -O2 -ffreestanding -fno-builtin -fno-stack-protector -fvisibility=hidden `
    -Wall -Wextra -Werror -nostdlib '-Wl,-soname,libown_crash.so' '-Wl,-z,now' `
    '-Wl,-z,max-page-size=16384' '-Wl,--no-undefined' $source -lc -o $output
if ($LASTEXITCODE -ne 0) { throw 'Own crash JNI compile/link failed.' }
& $strip --strip-unneeded $output
if ($LASTEXITCODE -ne 0) { throw 'Own crash JNI strip failed.' }
$symbols = @(& $readelf --dyn-syms --wide $output) -join "`n"
$headers = @(& $readelf -h -l -d $output) -join "`n"
if ($symbols -notmatch 'Java_dev_own_crash_NativeCrashBridge_nativeInstall') { throw 'Own JNI symbol missing.' }
if ($symbols -match 'Java_dev_yoo_|Java_h_Hchat_') { throw 'Stale first-party JNI owner.' }
if ($headers -notmatch 'AArch64' -or $headers -notmatch 'ELF64') { throw 'Wrong ELF ABI.' }
if ($headers -notmatch 'libown_crash.so' -or $headers -notmatch 'BIND_NOW') { throw 'Wrong SONAME/binding.' }
if ($headers -match 'RPATH|RUNPATH') { throw 'Unexpected host library path.' }
Write-Output 'OWN_CRASH_JNI=PASS; arm64-v8a; API27; 16KiB page alignment; new dev.own owner'
Get-FileHash -LiteralPath $output -Algorithm SHA256 | Select-Object Hash
