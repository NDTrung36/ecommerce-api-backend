# API Summary

## Auth

- `POST /api/v1/auth/register`
- `POST /api/v1/auth/login`
- `GET /api/v1/auth/me`

## Health

- `GET /api/v1/health`

## User

- `GET /api/v1/users/me`
- `PUT /api/v1/users/me`

## Category

- `GET /api/v1/categories`
- `GET /api/v1/categories/{slug}`
- `GET /api/v1/admin/categories`
- `GET /api/v1/admin/categories/{id}`
- `POST /api/v1/admin/categories`
- `PUT /api/v1/admin/categories/{id}`
- `PATCH /api/v1/admin/categories/{id}/status`
- `DELETE /api/v1/admin/categories/{id}`

## Product

- `GET /api/v1/products`
- `GET /api/v1/products/{slug}`
- `GET /api/v1/admin/products`
- `GET /api/v1/admin/products/{id}`
- `POST /api/v1/admin/products`
- `PUT /api/v1/admin/products/{id}`
- `PATCH /api/v1/admin/products/{id}/status`
- `DELETE /api/v1/admin/products/{id}`

## Cart

- `GET /api/v1/cart`
- `POST /api/v1/cart/items`
- `PUT /api/v1/cart/items/{itemId}`
- `DELETE /api/v1/cart/items/{itemId}`
- `DELETE /api/v1/cart`

## Order

- `POST /api/v1/orders`
- `GET /api/v1/orders/my-orders`
- `GET /api/v1/orders/{orderId}`
- `PATCH /api/v1/orders/{orderId}/cancel`

## Admin

- `GET /api/v1/admin/users`
- `GET /api/v1/admin/users/{userId}`
- `PATCH /api/v1/admin/users/{userId}/lock`
- `PATCH /api/v1/admin/users/{userId}/unlock`
- `DELETE /api/v1/admin/users/{userId}`
- `GET /api/v1/admin/orders`
- `GET /api/v1/admin/orders/{orderId}`
- `PATCH /api/v1/admin/orders/{orderId}/status`
- `PATCH /api/v1/admin/orders/{orderId}/payment-status`

## Access Notes

- Public endpoints: auth register/login, health, categories, products.
- Authenticated endpoints: user profile, cart, orders.
- Admin-only endpoints: `/api/v1/admin/**`.
