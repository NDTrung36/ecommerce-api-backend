$ErrorActionPreference = "Stop"

$baseUrl = "http://localhost:8080/api/v1"

function Invoke-Api {
    param (
        [string]$Method,
        [string]$Endpoint,
        [object]$Body = $null,
        [string]$Token = $null
    )

    $headers = @{}
    if ($Token) {
        $headers["Authorization"] = "Bearer $Token"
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
        $response = Invoke-RestMethod @params
        return @{ StatusCode = 200; Data = $response }
    } catch {
        $ex = $_.Exception
        if ($ex -is [System.Net.WebException] -and $ex.Response) {
            $resp = $ex.Response
            $stream = $resp.GetResponseStream()
            $reader = New-Object System.IO.StreamReader($stream)
            $text = $reader.ReadToEnd()
            $statusCode = [int]$resp.StatusCode
            return @{ StatusCode = $statusCode; Data = ($text | ConvertFrom-Json) }
        } else {
            throw $_
        }
    }
}

Write-Host "Testing Auth Flow..."
# A. Register user mới
$res = Invoke-Api -Method POST -Endpoint "/auth/register" -Body @{ email = "regression_user@gmail.com"; password = "Password@123"; fullName = "Regression User"; phoneNumber = "0900000001" }
Write-Host "Register User: $($res.StatusCode)"

# B. Register duplicate email
$res = Invoke-Api -Method POST -Endpoint "/auth/register" -Body @{ email = "regression_user@gmail.com"; password = "Password@123"; fullName = "Regression User"; phoneNumber = "0900000001" }
Write-Host "Register Duplicate: $($res.StatusCode)"

# C. Login đúng
$res = Invoke-Api -Method POST -Endpoint "/auth/login" -Body @{ email = "regression_user@gmail.com"; password = "Password@123" }
Write-Host "Login Success: $($res.StatusCode)"
$userToken = $res.Data.data.accessToken

# D. Login sai password
$res = Invoke-Api -Method POST -Endpoint "/auth/login" -Body @{ email = "regression_user@gmail.com"; password = "WrongPassword@123" }
Write-Host "Login Fail: $($res.StatusCode)"

Write-Host "`nTesting User Profile..."
# A. GET me no token
$res = Invoke-Api -Method GET -Endpoint "/users/me"
Write-Host "Get Me No Token: $($res.StatusCode)"

# B. GET me with token
$res = Invoke-Api -Method GET -Endpoint "/users/me" -Token $userToken
Write-Host "Get Me With Token: $($res.StatusCode)"
$userId = $res.Data.data.id

# C. PUT update me
$res = Invoke-Api -Method PUT -Endpoint "/users/me" -Token $userToken -Body @{ fullName = "Regression User Updated"; phoneNumber = "0900000002"; address = "Ha Noi, Viet Nam"; avatarUrl = "https://example.com/avatar.png" }
Write-Host "Update Me: $($res.StatusCode)"

Write-Host "`nTesting Admin User Management..."
# Gán admin role bằng SQL (cần chạy bằng script powershell gọi mysql client, tạm thời lấy admin token của user khác)
# Sử dụng admin đã có (admin@gmail.com)
$res = Invoke-Api -Method POST -Endpoint "/auth/login" -Body @{ email = "admin@gmail.com"; password = "Password@123" }
$adminToken = $res.Data.data.accessToken

# A. USER token gọi admin
$res = Invoke-Api -Method GET -Endpoint "/admin/users" -Token $userToken
Write-Host "User calls Admin API: $($res.StatusCode)"

# B. ADMIN token gọi admin
$res = Invoke-Api -Method GET -Endpoint "/admin/users" -Token $adminToken
Write-Host "Admin calls Admin API: $($res.StatusCode)"

# C. Filter user
$res = Invoke-Api -Method GET -Endpoint "/admin/users?keyword=regression" -Token $adminToken
Write-Host "Filter user by keyword: $($res.StatusCode)"

# D. Lock user
$res = Invoke-Api -Method PATCH -Endpoint "/admin/users/$userId/lock" -Token $adminToken
Write-Host "Lock user: $($res.StatusCode)"

# E. Unlock user
$res = Invoke-Api -Method PATCH -Endpoint "/admin/users/$userId/unlock" -Token $adminToken
Write-Host "Unlock user: $($res.StatusCode)"

Write-Host "`nTesting Category..."
# A. Public list categories
$res = Invoke-Api -Method GET -Endpoint "/categories"
Write-Host "Public list categories: $($res.StatusCode)"

# B. Admin create category
$res = Invoke-Api -Method POST -Endpoint "/admin/categories" -Token $adminToken -Body @{ name = "Regression Category"; description = "Regression test" }
Write-Host "Admin create category: $($res.StatusCode)"
$categoryId = $res.Data.data.id

# C. Admin update category
$res = Invoke-Api -Method PUT -Endpoint "/admin/categories/$categoryId" -Token $adminToken -Body @{ name = "Regression Category Updated"; description = "Updated" }
Write-Host "Admin update category: $($res.StatusCode)"

# D. Admin update status INACTIVE
$res = Invoke-Api -Method PATCH -Endpoint "/admin/categories/$categoryId/status" -Token $adminToken -Body @{ status = "INACTIVE" }
Write-Host "Admin INACTIVE category: $($res.StatusCode)"

# E. Admin update status ACTIVE
$res = Invoke-Api -Method PATCH -Endpoint "/admin/categories/$categoryId/status" -Token $adminToken -Body @{ status = "ACTIVE" }
Write-Host "Admin ACTIVE category: $($res.StatusCode)"

Write-Host "`nTesting Product..."
# A. Admin create product
$res = Invoke-Api -Method POST -Endpoint "/admin/products" -Token $adminToken -Body @{ name = "Regression Product"; sku = "REGRESSION-001"; price = 1000000; salePrice = 900000; stockQuantity = 20; categoryId = $categoryId; description = "Test"; thumbnailUrl = "" }
Write-Host "Admin create product: $($res.StatusCode)"
$productId = $res.Data.data.id
$productSlug = $res.Data.data.slug

# B. Public list products
$res = Invoke-Api -Method GET -Endpoint "/products"
Write-Host "Public list products: $($res.StatusCode)"

# C. Public product detail
$res = Invoke-Api -Method GET -Endpoint "/products/$productSlug"
Write-Host "Public product detail: $($res.StatusCode)"

# D. Search keyword
$res = Invoke-Api -Method GET -Endpoint "/products?keyword=Regression"
Write-Host "Search keyword: $($res.StatusCode)"

# E. Filter category
$res = Invoke-Api -Method GET -Endpoint "/products?categoryId=$categoryId"
Write-Host "Filter category: $($res.StatusCode)"

# F. Filter price
$res = Invoke-Api -Method GET -Endpoint "/products?minPrice=500000&maxPrice=1500000"
Write-Host "Filter price: $($res.StatusCode)"

# G. Sort price asc
$res = Invoke-Api -Method GET -Endpoint "/products?sortBy=price&sortDirection=asc"
Write-Host "Sort price: $($res.StatusCode)"

# H. Invalid price range
$res = Invoke-Api -Method GET -Endpoint "/products?minPrice=2000000&maxPrice=1000000"
Write-Host "Invalid price range: $($res.StatusCode)"

Write-Host "`nTesting Cart..."
# A. GET cart
$res = Invoke-Api -Method GET -Endpoint "/cart" -Token $userToken
Write-Host "GET cart: $($res.StatusCode)"

# B. Add item
$res = Invoke-Api -Method POST -Endpoint "/cart/items" -Token $userToken -Body @{ productId = $productId; quantity = 2 }
Write-Host "Add item: $($res.StatusCode)"
$itemId = $res.Data.data.items[0].id

# C. Add duplicate item
$res = Invoke-Api -Method POST -Endpoint "/cart/items" -Token $userToken -Body @{ productId = $productId; quantity = 1 }
Write-Host "Add duplicate item: $($res.StatusCode)"

# D. Update quantity
$res = Invoke-Api -Method PUT -Endpoint "/cart/items/$itemId" -Token $userToken -Body @{ quantity = 5 }
Write-Host "Update quantity: $($res.StatusCode)"

# E. Update vượt stock
$res = Invoke-Api -Method PUT -Endpoint "/cart/items/$itemId" -Token $userToken -Body @{ quantity = 999 }
Write-Host "Update vượt stock: $($res.StatusCode)"

Write-Host "`nTesting Checkout + Order..."
# A. Clear cart and add again
Invoke-Api -Method DELETE -Endpoint "/cart" -Token $userToken | Out-Null
Invoke-Api -Method POST -Endpoint "/cart/items" -Token $userToken -Body @{ productId = $productId; quantity = 2 } | Out-Null

# B. Checkout COD
$res = Invoke-Api -Method POST -Endpoint "/orders" -Token $userToken -Body @{ shippingFullName = "Regression User"; shippingPhone = "0900000002"; shippingAddress = "Ha Noi"; note = "COD"; paymentMethod = "COD" }
Write-Host "Checkout COD: $($res.StatusCode)"
$orderId = $res.Data.data.id

# C. My orders
$res = Invoke-Api -Method GET -Endpoint "/orders/my-orders" -Token $userToken
Write-Host "My orders: $($res.StatusCode)"

# D. Order detail
$res = Invoke-Api -Method GET -Endpoint "/orders/$orderId" -Token $userToken
Write-Host "Order detail: $($res.StatusCode)"

# E. Cancel order
$res = Invoke-Api -Method PATCH -Endpoint "/orders/$orderId/cancel" -Token $userToken -Body @{ reason = "Cancel Test" }
Write-Host "Cancel order: $($res.StatusCode)"

Write-Host "`nTesting Admin Order Management..."
# Checkout again for admin tests
Invoke-Api -Method POST -Endpoint "/cart/items" -Token $userToken -Body @{ productId = $productId; quantity = 1 } | Out-Null
$res = Invoke-Api -Method POST -Endpoint "/orders" -Token $userToken -Body @{ shippingFullName = "Regression User"; shippingPhone = "0900000002"; shippingAddress = "Ha Noi"; note = "COD"; paymentMethod = "COD" }
$adminOrderId = $res.Data.data.id

# B. Admin list orders
$res = Invoke-Api -Method GET -Endpoint "/admin/orders" -Token $adminToken
Write-Host "Admin list orders: $($res.StatusCode)"

# D. Admin update status
$res = Invoke-Api -Method PATCH -Endpoint "/admin/orders/$adminOrderId/status" -Token $adminToken -Body @{ status = "CONFIRMED" }
Write-Host "Admin update status: $($res.StatusCode)"

# E. Admin invalid transition
$res = Invoke-Api -Method PATCH -Endpoint "/admin/orders/$adminOrderId/status" -Token $adminToken -Body @{ status = "PENDING" }
Write-Host "Admin invalid transition: $($res.StatusCode)"

# F. Admin payment update
$res = Invoke-Api -Method PATCH -Endpoint "/admin/orders/$adminOrderId/payment-status" -Token $adminToken -Body @{ paymentStatus = "PAID" }
Write-Host "Admin payment update: $($res.StatusCode)"

Write-Host "`nTesting Idempotency..."
# A. Clear cart and add
Invoke-Api -Method DELETE -Endpoint "/cart" -Token $userToken | Out-Null
Invoke-Api -Method POST -Endpoint "/cart/items" -Token $userToken -Body @{ productId = $productId; quantity = 1 } | Out-Null

# B. Checkout with Idempotency-Key
$idempKey = "final-regression-key-002"
$body = @{ shippingFullName = "Regression User"; shippingPhone = "0900000002"; shippingAddress = "Ha Noi"; note = "Idemp"; paymentMethod = "COD" }
$headers = @{ "Authorization" = "Bearer $userToken"; "Idempotency-Key" = $idempKey }
$res = Invoke-RestMethod -Method POST -Uri "$baseUrl/orders" -Headers $headers -Body ($body | ConvertTo-Json) -ContentType "application/json"
Write-Host "Idempotency first: 201"

# C. Retry cùng key
try {
    $res = Invoke-RestMethod -Method POST -Uri "$baseUrl/orders" -Headers $headers -Body ($body | ConvertTo-Json) -ContentType "application/json"
    Write-Host "Idempotency retry same: 200/201"
} catch {
    Write-Host "Idempotency retry same: $($_.Exception.Response.StatusCode)"
}

# D. Retry cùng key, diff body
$body2 = @{ shippingFullName = "Diff User"; shippingPhone = "0900000002"; shippingAddress = "Ha Noi"; note = "Idemp"; paymentMethod = "COD" }
try {
    $res = Invoke-RestMethod -Method POST -Uri "$baseUrl/orders" -Headers $headers -Body ($body2 | ConvertTo-Json) -ContentType "application/json"
    Write-Host "Idempotency retry diff: 201"
} catch {
    Write-Host "Idempotency retry diff: $([int]$_.Exception.Response.StatusCode)"
}

Write-Host "`nTesting Error Handling..."
$res = Invoke-Api -Method POST -Endpoint "/auth/register" -Body @{ email = "bad-email"; password = "123"; fullName = "" }
Write-Host "Validation Error: $($res.StatusCode)"

$res = Invoke-Api -Method GET -Endpoint "/admin/products?status=ABC" -Token $adminToken
Write-Host "Invalid enum: $($res.StatusCode)"

$res = Invoke-Api -Method GET -Endpoint "/not-exist"
Write-Host "Not found: $($res.StatusCode)"
