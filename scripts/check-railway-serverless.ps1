param([string]$Environment = 'production')
$ErrorActionPreference = 'Stop'
$projectStatus = railway status --json | ConvertFrom-Json
if ($LASTEXITCODE -ne 0) { throw 'Railway status failed. Check CLI login/link.' }
$targetEnvironment = @($projectStatus.environments.edges.node | Where-Object name -eq $Environment)
if ($targetEnvironment.Count -ne 1) { throw 'Environment must resolve to exactly one target.' }
$query = 'query($service:String!,$env:String!){serviceInstance(serviceId:$service,environmentId:$env){sleepApplication numReplicas latestDeployment{id status meta}} serviceInstanceLimits(serviceId:$service,environmentId:$env)}'
$rows = @()
foreach ($target in @('tuna-shop', 'MySQL')) {
    $service = @($projectStatus.services.edges.node | Where-Object name -eq $target)
    if ($service.Count -ne 1) { throw "Missing service $target in linked project." }
    $result = $query | railway api --file - --raw-var "service=$($service[0].id)" --raw-var "env=$($targetEnvironment[0].id)" --compact | ConvertFrom-Json
    if ($LASTEXITCODE -ne 0 -or !$result.data) { throw "Read failed for $target." }
    $instance = $result.data.serviceInstance
    $latest = $instance.latestDeployment
    $meta = $latest.meta
    if ($meta -is [string]) { $meta = $meta | ConvertFrom-Json }
    $regions = $meta.serviceManifest.deploy.multiRegionConfig
    $appliedReplicas = if ($regions) { ($regions.PSObject.Properties.Value | Measure-Object -Property numReplicas -Sum).Sum } else { $meta.serviceManifest.deploy.numReplicas }
    $rows += [pscustomobject]@{
        Service = $target
        ConfiguredServerless = $instance.sleepApplication
        AppliedServerless = $meta.serviceManifest.deploy.sleepApplication
        Replicas = $instance.numReplicas
        AppliedReplicas = $appliedReplicas
        MemoryMB = $result.data.serviceInstanceLimits.containers.memoryBytes / 1000000
        CPU = $result.data.serviceInstanceLimits.containers.cpu
        Status = $latest.status
        Deployment = $latest.id
    }
}
$rows | Format-Table -AutoSize
if (@($rows | Where-Object { !$_.ConfiguredServerless -or !$_.AppliedServerless -or $_.Replicas -ne 1 -or $_.AppliedReplicas -ne 1 -or $_.MemoryMB -gt 500 -or $_.CPU -gt 1 -or $_.Status -notin @('SUCCESS','SLEEPING') }).Count) {
    throw 'Serverless verification failed or deployment is still in progress.'
}
Write-Output 'SERVERLESS_CONFIG_PASS (control-plane read only; no public URL/DB keep-alive)'
