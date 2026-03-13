# Test3 电商测试资料

## 页面清单
- `/` 首页
- `/register.html` 注册页
- `/login.html` 登录页
- `/reset-password.html` 重置密码页
- `/products.html` 商品列表页
- `/product-detail.html?id={id}` 商品详情页
- `/profile.html` 个人中心与地址管理页
- `/cart.html` 购物车页
- `/checkout.html` 结算页
- `/orders.html` 我的订单与退款页
- `/admin-dashboard.html` 后台总览
- `/admin-products.html` 商品管理
- `/admin-orders.html` 订单处理与退款审批
- `/admin-logs.html` 操作日志与库存调整
- `/test-tools.html` 测试支撑页

## UI 自动化推荐主链路
### 普通用户链路
1. 打开 `/register.html` 注册新用户
2. 跳转 `/products.html` 搜索商品并加入购物车
3. 进入 `/product-detail.html?id={id}` 从详情页加入购物车
4. 进入 `/profile.html` 管理默认地址
5. 进入 `/cart.html` 修改数量、勾选商品
6. 进入 `/checkout.html` 创建订单
7. 进入 `/orders.html` 模拟支付成功
8. 切换管理员登录并进入 `/admin-orders.html` 发货
9. 切回普通用户，在 `/orders.html` 确认收货
10. 再创建新订单并测试退款申请

### 后台链路
1. `/login.html` 用 `opsadmin / 123456` 登录
2. `/admin-dashboard.html` 查看统计
3. `/admin-products.html` 创建测试商品
4. `/admin-logs.html` 调整库存并核对日志
5. `/admin-orders.html` 查看全量订单
6. 发货订单
7. 审批退款

## 页面自动化稳定点
- 关键输入框和按钮使用了 `data-testid`
- 页面拆分明确，避免一个页面承载全部操作
- 登录后 token 和角色保存在 `localStorage`
- 页面数据全部通过真实接口加载，不依赖前端假数据

## 接口自动化推荐场景
- 注册成功、重复用户名失败
- 登录成功、密码错误失败
- 商品搜索关键字命中与未命中
- 加入购物车、更新数量、取消勾选、删除
- 使用同一个 `idempotencyKey` 重复下单
- 支付成功、支付失败、支付超时
- 商品详情查询
- 个人资料更新、地址新增、地址删除
- 未支付订单取消
- 已发货订单确认收货
- 已支付订单申请退款
- 后台审批退款
- 后台库存调整、日志查询
- 管理员接口使用普通用户 token 访问返回 `FORBIDDEN`

## JMeter 推荐压测场景
- 商品列表读压测: `GET /api/products`
- 登录压测: `POST /api/auth/login`
- 购物车写操作压测: `POST /api/cart/items`
- 下单压测: `POST /api/orders`
- 支付回调压测: `POST /api/test-support/mock-payment-callback`
- 订单查询混合压测: `GET /api/orders`

## 压测前准备
1. 调用 `/api/test-support/reset-demo`
2. 调用 `/api/test-support/seed-products?count=20`
3. 使用外部脚本批量注册用户
4. 为下单压测准备不同的 `idempotencyKey`
5. 若测试低库存超卖，请把单个商品库存改小并集中请求

## 验收检查清单
- 普通用户可以完整完成注册、登录、浏览、加购、下单、支付、退款申请
- 管理员可以完成商品创建、订单查询、发货、退款审批
- Swagger 文档可访问
- 测试支撑接口可访问
- 数据库健康检查正常

## 当前验证说明
- 代码已按页面拆分和接口链路实现
- 当前环境缺少可用 `mvn` 命令，因此我未能在这里实际启动应用做最终运行验证
- 若本机已安装 Maven，可运行 `mvn spring-boot:run` 后访问上述页面验证
