# Test3 电商测试系统接口文档

## 文档入口
- Swagger UI: `/swagger-ui.html`
- OpenAPI JSON: `/v3/api-docs`
- 健康检查: `/api/health/db`

统一响应结构：

```json
{
  "code": "SUCCESS",
  "message": "OK",
  "traceId": "uuid",
  "data": {}
}
```

常见错误码：
- `UNAUTHORIZED`: 未登录或 token 无效
- `FORBIDDEN`: 权限不足
- `VALIDATION_ERROR`: 参数校验失败
- `USERNAME_EXISTS`: 用户名已存在
- `LOGIN_FAILED`: 登录失败
- `PRODUCT_NOT_FOUND`: 商品不存在
- `EMPTY_CART`: 购物车没有勾选项
- `INSUFFICIENT_STOCK`: 库存不足
- `ORDER_NOT_PAYABLE`: 订单不可支付
- `ORDER_ALREADY_PAID`: 订单已支付
- `REFUND_DUPLICATED`: 退款已存在

## 1. 鉴权接口

### 注册
- `POST /api/auth/register`

请求示例：

```json
{
  "username": "buyer02",
  "password": "123456",
  "phone": "13800000022"
}
```

### 登录
- `POST /api/auth/login`

请求示例：

```json
{
  "username": "buyer01",
  "password": "123456"
}
```

成功响应 `data`：

```json
{
  "userId": 1,
  "username": "buyer01",
  "role": "CUSTOMER",
  "token": "uuid-token"
}
```

### 当前用户
- `GET /api/auth/me`
- Header: `Authorization: Bearer {token}`

### 登出
- `POST /api/auth/logout`
- Header: `Authorization: Bearer {token}`

### 重置密码
- `POST /api/auth/reset-password`

```json
{
  "username": "buyer01",
  "newPassword": "123456"
}
```

## 2. 商品接口

### 商品列表
- `GET /api/products?keyword=&includeInactive=false`

### 商品详情
- `GET /api/products/{id}`

### 后台新增商品
- `POST /api/admin/products`
- Header: `Authorization: Bearer {adminToken}`

```json
{
  "name": "自动化测试商品",
  "sku": "AUTO-SKU-001",
  "category": "AUTOMATION",
  "description": "供自动化测试使用",
  "price": 59.90,
  "stock": 50,
  "status": "ACTIVE"
}
```

### 后台更新商品
- `PUT /api/admin/products/{id}`

### 后台增加库存
- `POST /api/admin/products/{id}/stock-adjust`

```json
{
  "delta": 10,
  "reason": "补货用于回归测试"
}
```

## 2.1 用户中心接口

### 查看个人资料
- `GET /api/user/profile`

### 更新个人资料
- `PUT /api/user/profile`

```json
{
  "phone": "13800000009"
}
```

### 查看地址列表
- `GET /api/user/addresses`

### 新增地址
- `POST /api/user/addresses`

```json
{
  "receiverName": "测试用户",
  "receiverPhone": "13800000001",
  "province": "上海市",
  "city": "上海市",
  "detailAddress": "浦东新区测试路 88 号",
  "isDefault": true
}
```

### 更新地址
- `PUT /api/user/addresses/{addressId}`

### 删除地址
- `DELETE /api/user/addresses/{addressId}`

## 3. 购物车接口

### 查看购物车
- `GET /api/cart`
- Header: `Authorization: Bearer {token}`

### 加入购物车
- `POST /api/cart/items`

```json
{
  "productId": 1,
  "quantity": 1
}
```

### 更新购物车项
- `PUT /api/cart/items/{cartItemId}`

```json
{
  "quantity": 2,
  "checked": true
}
```

### 删除购物车项
- `DELETE /api/cart/items/{cartItemId}`

## 4. 订单接口

### 创建订单
- `POST /api/orders`
- Header: `Authorization: Bearer {token}`

```json
{
  "idempotencyKey": "idem-demo-001",
  "receiverName": "测试用户",
  "receiverPhone": "13800000001",
  "address": "上海市浦东新区测试路 88 号"
}
```

说明：
- 订单从已勾选的购物车项生成
- `idempotencyKey` 用于重复提交幂等测试
- 下单时执行库存条件更新，防止超卖

### 我的订单列表
- `GET /api/orders`

### 订单详情
- `GET /api/orders/{orderId}`

### 取消订单
- `POST /api/orders/{orderId}/cancel`
- 仅支持未支付订单

### 确认收货
- `POST /api/orders/{orderId}/confirm-delivery`
- 仅支持已发货订单

### 后台查看所有订单
- `GET /api/admin/orders`

### 后台发货
- `POST /api/admin/orders/{orderId}/ship?trackingNo=SF-TEST-001`

## 5. 支付接口

### 模拟支付
- `POST /api/payments/pay`

```json
{
  "orderId": 1,
  "scenario": "SUCCESS"
}
```

`scenario` 支持：
- `SUCCESS`
- `FAILED`
- `TIMEOUT`

### 模拟支付回调
- `POST /api/test-support/mock-payment-callback?orderId=1&scenario=SUCCESS`

## 6. 退款接口

### 申请退款
- `POST /api/refunds`

```json
{
  "orderId": 1,
  "amount": 99.00,
  "reason": "自动化测试退款"
}
```

### 查看我的退款记录
- `GET /api/refunds`

### 后台审批退款
- `POST /api/admin/refunds/{refundId}/approve`

## 7. 后台统计接口

### 后台总览
- `GET /api/admin/dashboard`

返回字段：
- `users`
- `products`
- `orders`
- `paidOrders`
- `pendingRefunds`

### 后台操作日志
- `GET /api/admin/logs?limit=30`

## 8. 测试支撑接口

### 重置演示数据
- `POST /api/test-support/reset-demo`

作用：
- 清空订单、支付、退款、购物车、日志
- 重置种子商品库存
- 清除普通用户 token

### 批量生成压测商品
- `POST /api/test-support/seed-products?count=20`

### 数据库健康检查
- `GET /api/health/db`

## 9. 默认测试账号
- 普通用户: `buyer01 / 123456`
- 运营管理员: `opsadmin / 123456`
- 仓库管理员: `warehouse / 123456`
