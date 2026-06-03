$ErrorActionPreference = "Stop"

$baseUrl = "http://localhost:8080/api/v1"

# Assert Helpers
$global:FailedTests = @()

function Assert-Equals {
    param ($Expected, $Actual, $Message)
    if ($Expected -ne $Actual) {
        Write-Host "FAIL: $Message - Expected: $Expected, Actual: $Actual" -ForegroundColor Red
        $global:FailedTests += $Message
    } else {
        Write-Host "PASS: $Message" -ForegroundColor Green
    }
}

function Assert-NotNull {
    param ($Value, $Message)
    if ($null -eq $Value -or $Value -eq "") {
        Write-Host "FAIL: $Message - Expected Not Null, got Null" -ForegroundColor Red
        $global:FailedTests += $Message
    } else {
        Write-Host "PASS: $Message" -ForegroundColor Green
    }
}

function Invoke-Api {
    param (
        [string]$Method,
        [string]$Endpoint,
        [object]$Body = $null,
        [string]$Token = $null,
        [hashtable]$AdditionalHeaders = @{}
    )

    $headers = @{}
    if ($Token) {
        $headers["Authorization"] = "Bearer $Token"
    }
    foreach ($key in $AdditionalHeaders.Keys) {
        $headers[$key] = $AdditionalHeaders[$key]
    }

    $uri = "$baseUrl$Endpoint"

    $params = @{
        Uri = $uri
        Method = $Method
        Headers = $headers
    }

    if ($Body) {
        $params["Body"] = ($Body | ConvertTo-Json -Depth 10)
        $params["ContentType"] = "application/json"
    }

    try {
        $response = Invoke-WebRequest @params -UseBasicParsing
        $data = $null
        if ($response.Content) {
            $data = $response.Content | ConvertFrom-Json
        }
        return @{ StatusCode = [int]$response.StatusCode; Data = $data }
    } catch {
        $ex = $_.Exception
        if ($ex -is [System.Net.WebException] -and $ex.Response) {
            $resp = $ex.Response
            $stream = $resp.GetResponseStream()
            $reader = New-Object System.IO.StreamReader($stream)
            $text = $reader.ReadToEnd()
            $statusCode = [int]$resp.StatusCode
            $data = $null
            if ($text) {
                $data = $text | ConvertFrom-Json
            }
            return @{ StatusCode = $statusCode; Data = $data }
        } else {
            throw $_
        }
    }
}

# Run ID for unique test data
$runId = Get-Date -Format "yyyyMMddHHmmss"
$userEmail = "regression_$runId@gmail.com"
$catName = "Category $runId"
$prodName = "Product $runId"
$sku = "SKU-$runId"
$idempKey = "KEY-$runId"

$adminEmail = $env:ADMIN_EMAIL
if (-not $adminEmail) { $adminEmail = "admin@gmail.com" }
$adminPass = $env:ADMIN_PASSWORD
if (-not $adminPass) { $adminPass = "Password@123" }

Write-Host "Starting Regression Test Suite (RunId: $runId)" -ForegroundColor Cyan

# Prepare Admin Login
$res = Invoke-Api -Method POST -Endpoint "/auth/login" -Body @{ email = $adminEmail; password = $adminPass }
if ($res.StatusCode -ne 200) {
    Write-Host "Admin account is required for regression test. Please create/give ROLE_ADMIN first to $adminEmail" -ForegroundColor Red
    exit 1
}
$adminToken = $res.Data.data.accessToken

Write-Host "`nTesting Auth Flow..." -ForegroundColor Yellow
# A. Register user mới
$res = Invoke-Api -Method POST -Endpoint "/auth/register" -Body @{ email = $userEmail; password = "Password@123"; fullName = "Regression User"; phoneNumber = "0900000001" }
Assert-Equals 201 $res.StatusCode "Register User (201 Created)"
Assert-NotNull $res.Data.data.id "Register User Data"

# B. Register duplicate email
$res = Invoke-Api -Method POST -Endpoint "/auth/register" -Body @{ email = $userEmail; password = "Password@123"; fullName = "Regression User"; phoneNumber = "0900000001" }
Assert-Equals 409 $res.StatusCode "Register Duplicate Email (409 Conflict)"

# C. Login đúng
$res = Invoke-Api -Method POST -Endpoint "/auth/login" -Body @{ email = $userEmail; password = "Password@123" }
Assert-Equals 200 $res.StatusCode "Login Success (200 OK)"
$userToken = $res.Data.data.accessToken
Assert-NotNull $userToken "Login Access Token"

# D. Login sai password
$res = Invoke-Api -Method POST -Endpoint "/auth/login" -Body @{ email = $userEmail; password = "WrongPassword@123" }
Assert-Equals 401 $res.StatusCode "Login Invalid Password (401 Unauthorized)"

Write-Host "`nTesting User Profile..." -ForegroundColor Yellow
$res = Invoke-Api -Method GET -Endpoint "/users/me"
Assert-Equals 401 $res.StatusCode "Get Profile No Token (401 Unauthorized)"

$res = Invoke-Api -Method GET -Endpoint "/users/me" -Token $userToken
Assert-Equals 200 $res.StatusCode "Get Profile With Token (200 OK)"
$userId = $res.Data.data.id

$res = Invoke-Api -Method PUT -Endpoint "/users/me" -Token $userToken -Body @{ fullName = "Updated User"; phoneNumber = "0900000002"; address = "Ha Noi, Viet Nam"; avatarUrl = "https://example.com/avatar.png" }
Assert-Equals 200 $res.StatusCode "Update Profile (200 OK)"
Assert-Equals "Updated User" $res.Data.data.fullName "Update Profile Applied"

Write-Host "`nTesting Admin User Management..." -ForegroundColor Yellow
$res = Invoke-Api -Method GET -Endpoint "/admin/users" -Token $userToken
Assert-Equals 403 $res.StatusCode "User calls Admin API (403 Forbidden)"

$res = Invoke-Api -Method GET -Endpoint "/admin/users" -Token $adminToken
Assert-Equals 200 $res.StatusCode "Admin calls Admin API (200 OK)"

# Lock User
$res = Invoke-Api -Method PATCH -Endpoint "/admin/users/$userId/lock" -Token $adminToken
Assert-Equals 200 $res.StatusCode "Admin Lock User (200 OK)"

# Old token verify
$res = Invoke-Api -Method GET -Endpoint "/users/me" -Token $userToken
Assert-Equals 401 $res.StatusCode "Old token after Lock (401 Unauthorized)"

# Unlock User
$res = Invoke-Api -Method PATCH -Endpoint "/admin/users/$userId/unlock" -Token $adminToken
Assert-Equals 200 $res.StatusCode "Admin Unlock User (200 OK)"

# Login again
$res = Invoke-Api -Method POST -Endpoint "/auth/login" -Body @{ email = $userEmail; password = "Password@123" }
$userToken = $res.Data.data.accessToken

Write-Host "`nTesting Category..." -ForegroundColor Yellow
$res = Invoke-Api -Method POST -Endpoint "/admin/categories" -Token $adminToken -Body @{ name = $catName; description = "Desc" }
Assert-Equals 201 $res.StatusCode "Admin Create Category (201 Created)"
$categoryId = $res.Data.data.id

$res = Invoke-Api -Method GET -Endpoint "/categories"
Assert-Equals 200 $res.StatusCode "Public list categories (200 OK)"

$res = Invoke-Api -Method PATCH -Endpoint "/admin/categories/$categoryId/status" -Token $adminToken -Body @{ status = "INACTIVE" }
Assert-Equals 200 $res.StatusCode "Admin INACTIVE category (200 OK)"

$res = Invoke-Api -Method GET -Endpoint "/categories"
$found = $false
if ($res.Data.data.content) {
    foreach ($cat in $res.Data.data.content) {
        if ($cat.id -eq $categoryId) { $found = $true }
    }
}
Assert-Equals $false $found "INACTIVE category hidden from public list"

$res = Invoke-Api -Method PATCH -Endpoint "/admin/categories/$categoryId/status" -Token $adminToken -Body @{ status = "ACTIVE" }
Assert-Equals 200 $res.StatusCode "Admin ACTIVE category (200 OK)"

Write-Host "`nTesting Product..." -ForegroundColor Yellow
$res = Invoke-Api -Method POST -Endpoint "/admin/products" -Token $adminToken -Body @{ name = $prodName; sku = $sku; price = 1000000; salePrice = 900000; stockQuantity = 20; categoryId = $categoryId; description = "Test"; thumbnailUrl = "" }
Assert-Equals 201 $res.StatusCode "Admin Create Product (201 Created)"
$productId = $res.Data.data.id
$productSlug = $res.Data.data.slug

$res = Invoke-Api -Method GET -Endpoint "/products/$productSlug"
Assert-Equals 200 $res.StatusCode "Public product detail (200 OK)"

$res = Invoke-Api -Method GET -Endpoint "/products?keyword=$runId"
Assert-Equals 200 $res.StatusCode "Product search keyword (200 OK)"
Assert-Equals $productId $res.Data.data.content[0].id "Product found in search"

$res = Invoke-Api -Method GET -Endpoint "/products?categoryId=$categoryId"
Assert-Equals 200 $res.StatusCode "Product filter category (200 OK)"
Assert-Equals $productId $res.Data.data.content[0].id "Product found by category"

$res = Invoke-Api -Method GET -Endpoint "/products?minPrice=500000&maxPrice=1500000"
Assert-Equals 200 $res.StatusCode "Product filter price range (200 OK)"

$res = Invoke-Api -Method GET -Endpoint "/products?sortBy=price&sortDirection=asc"
Assert-Equals 200 $res.StatusCode "Product sort price asc (200 OK)"

$res = Invoke-Api -Method GET -Endpoint "/products?minPrice=2000000&maxPrice=1000000"
Assert-Equals 400 $res.StatusCode "Invalid price range filter (400 Bad Request)"

Write-Host "`nTesting Cart..." -ForegroundColor Yellow
Invoke-Api -Method DELETE -Endpoint "/cart" -Token $userToken | Out-Null
$res = Invoke-Api -Method POST -Endpoint "/cart/items" -Token $userToken -Body @{ productId = $productId; quantity = 2 }
Assert-Equals 200 $res.StatusCode "Add item (200 OK)"
$itemId = $res.Data.data.items[0].itemId
Assert-NotNull $itemId "Cart Item ID Extracted"

$res = Invoke-Api -Method POST -Endpoint "/cart/items" -Token $userToken -Body @{ productId = $productId; quantity = 1 }
Assert-Equals 3 $res.Data.data.items[0].quantity "Duplicate Add (Quantity sum)"

$res = Invoke-Api -Method PUT -Endpoint "/cart/items/$itemId" -Token $userToken -Body @{ quantity = 5 }
Assert-Equals 200 $res.StatusCode "Update quantity (200 OK)"
Assert-Equals 5 $res.Data.data.items[0].quantity "Update quantity value"

$res = Invoke-Api -Method PUT -Endpoint "/cart/items/$itemId" -Token $userToken -Body @{ quantity = 999 }
Assert-Equals 400 $res.StatusCode "Update exceed stock (400 Bad Request)"

Write-Host "`nTesting Checkout + Order..." -ForegroundColor Yellow
Invoke-Api -Method DELETE -Endpoint "/cart" -Token $userToken | Out-Null
Invoke-Api -Method POST -Endpoint "/cart/items" -Token $userToken -Body @{ productId = $productId; quantity = 2 } | Out-Null

$res = Invoke-Api -Method POST -Endpoint "/orders" -Token $userToken -Body @{ shippingFullName = "User"; shippingPhone = "0900"; shippingAddress = "HN"; note = "COD"; paymentMethod = "COD" }
Assert-Equals 201 $res.StatusCode "Checkout COD (201 Created)"
$orderId = $res.Data.data.id

$res = Invoke-Api -Method GET -Endpoint "/orders/$orderId" -Token $userToken
Assert-Equals 200 $res.StatusCode "Order Detail (200 OK)"

$res = Invoke-Api -Method PATCH -Endpoint "/orders/$orderId/cancel" -Token $userToken -Body @{ reason = "Cancel Test" }
Assert-Equals 200 $res.StatusCode "Cancel order (200 OK)"

Write-Host "`nTesting Admin Order Management..." -ForegroundColor Yellow
# Create PENDING order
Invoke-Api -Method POST -Endpoint "/cart/items" -Token $userToken -Body @{ productId = $productId; quantity = 1 } | Out-Null
$res = Invoke-Api -Method POST -Endpoint "/orders" -Token $userToken -Body @{ shippingFullName = "User"; shippingPhone = "0900"; shippingAddress = "HN"; note = "COD"; paymentMethod = "COD" }
$pendingOrderId = $res.Data.data.id

$res = Invoke-Api -Method GET -Endpoint "/admin/orders" -Token $adminToken
Assert-Equals 200 $res.StatusCode "Admin list orders (200 OK)"

$res = Invoke-Api -Method PATCH -Endpoint "/admin/orders/$pendingOrderId/status" -Token $adminToken -Body @{ status = "DELIVERED" }
Assert-Equals 400 $res.StatusCode "Admin invalid transition PENDING -> DELIVERED (400 Bad Request)"

$res = Invoke-Api -Method PATCH -Endpoint "/admin/orders/$pendingOrderId/status" -Token $adminToken -Body @{ status = "CONFIRMED" }
Assert-Equals 200 $res.StatusCode "Admin update status CONFIRMED (200 OK)"

$res = Invoke-Api -Method PATCH -Endpoint "/admin/orders/$pendingOrderId/payment-status" -Token $adminToken -Body @{ paymentStatus = "PAID" }
Assert-Equals 200 $res.StatusCode "Admin payment status (200 OK)"
Assert-Equals "PAID" $res.Data.data.paymentStatus "Payment status updated to PAID"

Write-Host "`nTesting Idempotency..." -ForegroundColor Yellow
Invoke-Api -Method DELETE -Endpoint "/cart" -Token $userToken | Out-Null
Invoke-Api -Method POST -Endpoint "/cart/items" -Token $userToken -Body @{ productId = $productId; quantity = 1 } | Out-Null

$resProdBefore = Invoke-Api -Method GET -Endpoint "/products/$productSlug"
$stockBefore = $resProdBefore.Data.data.stockQuantity

$body = @{ shippingFullName = "User"; shippingPhone = "0900"; shippingAddress = "HN"; note = "Idemp"; paymentMethod = "COD" }
$res = Invoke-Api -Method POST -Endpoint "/orders" -Token $userToken -Body $body -AdditionalHeaders @{ "Idempotency-Key" = $idempKey }
Assert-Equals 201 $res.StatusCode "Idempotency First (201 Created)"
$idempOrderId = $res.Data.data.id
$idempOrderCode = $res.Data.data.orderCode

$resProdAfterFirst = Invoke-Api -Method GET -Endpoint "/products/$productSlug"
$stockAfterFirst = $resProdAfterFirst.Data.data.stockQuantity
Assert-Equals ($stockBefore - 1) $stockAfterFirst "Idempotency First Stock Deduction"

$res2 = Invoke-Api -Method POST -Endpoint "/orders" -Token $userToken -Body $body -AdditionalHeaders @{ "Idempotency-Key" = $idempKey }
Assert-Equals 201 $res2.StatusCode "Idempotency Retry Same (201 Created)"
Assert-Equals $idempOrderId $res2.Data.data.id "Idempotency Retry OrderId Matches"
Assert-Equals $idempOrderCode $res2.Data.data.orderCode "Idempotency Retry OrderCode Matches"

$resProdAfterRetry = Invoke-Api -Method GET -Endpoint "/products/$productSlug"
$stockAfterRetry = $resProdAfterRetry.Data.data.stockQuantity
Assert-Equals $stockAfterFirst $stockAfterRetry "Idempotency Retry No Stock Deduction"

$bodyDiff = @{ shippingFullName = "DiffUser"; shippingPhone = "0900"; shippingAddress = "HN"; note = "Idemp"; paymentMethod = "COD" }
$res3 = Invoke-Api -Method POST -Endpoint "/orders" -Token $userToken -Body $bodyDiff -AdditionalHeaders @{ "Idempotency-Key" = $idempKey }
Assert-Equals 409 $res3.StatusCode "Idempotency Retry Diff (409 Conflict)"

Write-Host "`nTesting Error Handling..." -ForegroundColor Yellow
$res = Invoke-Api -Method POST -Endpoint "/auth/register" -Body @{ email = "bad-email"; password = "123"; fullName = "" }
Assert-Equals 400 $res.StatusCode "Validation Register (400 Bad Request)"

$res = Invoke-Api -Method GET -Endpoint "/admin/products?status=ABC" -Token $adminToken
Assert-Equals 400 $res.StatusCode "Invalid enum (400 Bad Request)"

$res = Invoke-Api -Method GET -Endpoint "/not-exist"
Assert-Equals 401 $res.StatusCode "Not exist no token (401 Unauthorized via Spring Security)"
$res = Invoke-Api -Method GET -Endpoint "/not-exist" -Token $userToken
Assert-Equals 404 $res.StatusCode "Not exist with token (404 Not Found)"

Write-Host "`n=== Test Suite Completed ==="
if ($global:FailedTests.Count -gt 0) {
    Write-Host "Tests Failed: $($global:FailedTests.Count)" -ForegroundColor Red
    foreach ($err in $global:FailedTests) {
        Write-Host " - $err" -ForegroundColor Red
    }
    exit 1
} else {
    Write-Host "ALL TESTS PASSED!" -ForegroundColor Green
    exit 0
}
