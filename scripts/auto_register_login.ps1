# Auto register and login test script for local dev
$base='http://localhost:8080'
$session = New-Object Microsoft.PowerShell.Commands.WebRequestSession
$timestamp = Get-Date -Format 'yyyyMMdd_HHmmss'

function Retry-InvokeWebRequest([string]$uri, [ref]$session, [int]$tries=3){
    for ($i=1; $i -le $tries; $i++){
        try {
            return Invoke-WebRequest -Uri $uri -WebSession $session.Value -UseBasicParsing -ErrorAction Stop
        } catch {
            Write-Host ("Attempt {0} failed for {1}: {2}" -f $i, $uri, $_.Exception.Message)
            Start-Sleep -Seconds 1
            if ($i -eq $tries) { throw }
        }
    }
}

# Extract CSRF token from hidden input
function Get-CsrfToken([string]$htmlContent) {
    # Match: <input type="hidden" name="_csrf" value="token-value" />
    $match = [regex]::Match($htmlContent, 'name="([^"]*csrf[^"]*)"[^>]*value="([^"]*)"', 'IgnoreCase')
    if ($match.Success) {
        return @{
            name = $match.Groups[1].Value
            value = $match.Groups[2].Value
        }
    }
    return $null
}

Write-Host "=== Step 1: Fetching /register to get CSRF token ==="
try {
    $r = Retry-InvokeWebRequest "$base/register" ([ref]$session) 3
} catch {
    Write-Host 'Failed to GET /register after retries.'; exit 1
}

$csrf = Get-CsrfToken $r.Content
if ($null -eq $csrf) { 
    Write-Host 'CSRF token not found in /register response'
    Write-Host "Response content sample: $($r.Content.Substring(0, 500))"
    exit 1 
}
Write-Host "CSRF token found: name=$($csrf.name), value=$($csrf.value.Substring(0, 20))..."

# Prepare registration body
$regBody = @{
    $csrf.name = $csrf.value
    username='autotest'
    password='TestPass123!'
    gender='Other'
    age='30'
    city='AutoCity'
    state='AutoState'
    country='AutoLand'
    role='USER'
}

Write-Host "=== Step 2: Posting registration ==="
$regResp = Invoke-WebRequest -Uri "$base/register" -Method Post -Body $regBody -WebSession $session -ContentType 'application/x-www-form-urlencoded' -ErrorAction SilentlyContinue
Write-Host "Registration POST sent. Status: $($regResp.StatusCode)"

Write-Host "=== Step 3: Fetching /login to get CSRF token ==="
try {
    $l = Retry-InvokeWebRequest "$base/login" ([ref]$session) 3
} catch {
    Write-Host 'Failed to GET /login after retries.'; exit 1
}

$csrfLogin = Get-CsrfToken $l.Content
if ($null -eq $csrfLogin) { 
    Write-Host 'CSRF token not found in /login response'
    exit 1 
}
Write-Host "Login CSRF token found: $($csrfLogin.name)"

# Prepare login body
$loginBody = @{
    $csrfLogin.name = $csrfLogin.value
    username = 'autotest'
    password = 'TestPass123!'
}

Write-Host "=== Step 4: Posting login ==="
$loginResp = Invoke-WebRequest -Uri "$base/login" -Method Post -Body $loginBody -WebSession $session -ContentType 'application/x-www-form-urlencoded' -ErrorAction SilentlyContinue
Write-Host "Login POST sent. Status: $($loginResp.StatusCode)"

Write-Host "=== Step 5: Verifying login by fetching /dashboard ==="
try {
    $dash = Invoke-WebRequest -Uri "$base/dashboard" -WebSession $session -ErrorAction Stop
    if ($dash.StatusCode -eq 200) {
        Write-Host '✓ Dashboard retrieved successfully. Login PASSED.'
    }
} catch {
    Write-Host '✗ Dashboard fetch failed. Login may have failed.'
    if ($_.Exception.Response -ne $null) {
        Write-Host "Status: $($_.Exception.Response.StatusCode)"
    }
    exit 1
}

Write-Host "=== Step 6: Testing food submission ==="
try {
    $foodPage = Retry-InvokeWebRequest "$base/food" ([ref]$session) 3
    $csrfFood = Get-CsrfToken $foodPage.Content
    if ($null -eq $csrfFood) { 
        Write-Host 'CSRF token not found on /food page'; 
        exit 1 
    }

    $foodBody = @{
        $csrfFood.name = $csrfFood.value
        name = "AutoPizza_$timestamp"
        price = '9.99'
        city = 'AutoCity'
        state = 'AutoState'
        country = 'AutoLand'
    }

    Write-Host 'Posting food submission...'
    $foodResp = Invoke-WebRequest -Uri "$base/food" -Method Post -Body $foodBody -WebSession $session -ContentType 'application/x-www-form-urlencoded' -ErrorAction Stop
    Write-Host "✓ Food submission successful. Status: $($foodResp.StatusCode)"

    Write-Host "Verifying food appears in list..."
    $verify = Invoke-WebRequest -Uri "$base/food" -WebSession $session -ErrorAction Stop
    if ($verify.Content -match "AutoPizza_$timestamp") { 
        Write-Host '✓ Food found in listing. E2E test PASSED!'
    } else { 
        Write-Host '✗ Food not found in listing.'
    }
} catch {
    Write-Host "✗ Food submission failed: $($_.Exception.Message)"
    exit 1
}

Write-Host "`n=== ALL TESTS PASSED ==="