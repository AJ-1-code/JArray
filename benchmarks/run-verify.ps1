# Verification run for the Phase 5 changes (about 45 minutes). Windows PowerShell; run from the repo root:
#     powershell -ExecutionPolicy Bypass -File benchmarks\run-verify.ps1
# Resumable: a chunk whose result file already exists is skipped, so you can stop and continue later.
# Close other applications and keep the laptop plugged in, exactly as for the first run.

$common = "-f 2 -wi 3 -w 1s -i 5 -r 1s -prof gc -rf json"
$chunks = [ordered]@{
  "copy"      = "jarray.bench.CopyBench.(strided|transposeCopy|partial)_.* jarray.bench.CopyBench.full_(intArrayCopyOf|arrayList|jarray)$ -p n=1024,100000"
  "multidim"  = "jarray.bench.MultiDimBench.(concat|flatten|sliceSum|transposeSum)_.* -p n=1024,100000"
  "dynamic"   = "jarray.bench.DynamicBench.(appendGrow|appendPrealloc|pushPop|churn)_.* -p n=1024,100000"
  "temporary" = "jarray.bench.WorkloadBench.temporary_.* -p n=8,1024,100000"
  "access"    = "jarray.bench.AccessBench.(seqRead|randomRead)_(intArray|arrayList|jarray)$ -p n=1024,100000"
  "api"       = "jarray.bench.ApiBench -p n=1024,100000"
  "peers"     = "jarray.bench.PeerBench.(appendGrow|appendPrealloc|seqRead|randomRead)_.* -p n=1024,100000"
}
New-Item -ItemType Directory -Force benchmarks\results | Out-Null
foreach ($name in $chunks.Keys) {
  $out = "results/verify-$name.json"
  if (Test-Path "benchmarks\results\verify-$name.json") { Write-Host "skip $name (already done)"; continue }
  Write-Host "=== $name ==="
  .\gradlew.bat :benchmarks:jmh "-PjmhArgs=$($chunks[$name]) $common -rff $out"
}
Write-Host "Done. Zip and send:  Compress-Archive -Path benchmarks\results\verify-*.json -DestinationPath jarray-verify.zip -Force"
