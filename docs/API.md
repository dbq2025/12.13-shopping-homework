# HTTP 接口契约 v1

开发基线，尚未实现。表中路径已含 /api。GET 参数为查询串，{id} 或 {productId} 为路径 ID，其余默认 JSON 请求体。无表示不传。公开无需登录，登录允许 USER、ADMIN，用户仅 USER 本人，管理仅 ADMIN。保护接口传 `Authorization: Bearer <JWT>`。禁止通过请求指定本人 ID 或注册角色。

## 通用类型

- s 为字符串，i 为 JSON 整数，b 为布尔值，ID 为十进制正整数字符串，money 为两位小数字符串（元），time 为带 +08:00 偏移的 ISO 8601 时间。T[] 表示数组。字段默认必填，? 表示请求可省略，T/null 表示响应可能为空。A + B 表示平铺合并字段。
- P 为 page?:i 从 1 开始默认 1、size?:i 默认 20 上限 100。Page<T> 为 records:T[]、total:i、page:i、size:i。无数据 records 为空。分页默认 id 降序，分类按 sort、id 升序。keyword:s 为去空白后的名称包含匹配，用户匹配邮箱或昵称。
- HTTP 200 成功，JSON 外层固定 code:i=0、message:s、data:表中返回类型。无数据的操作 data 为 null。错误 data 为 null，message 用于展示。401 清理当前会话回对应登录页，403 显示无权访问。
- 400 为 40001 参数错误、40002 验证码无效。401 为 40101 凭据不匹配、40102 Token 缺失或失效。403 为 40301 角色不足、40302 账号禁用。404 为 40401 不存在或非本人资源。409 为 40901 重复或被引用、40902 商品或规格不可售、40903 库存不足、40904 状态冲突、40905 结算内容变化。413 为 41301 文件过大。500 为 50001 系统异常。

## M1 · 认证和资料

Role = USER / ADMIN。AccountStatus = ENABLED / DISABLED。User = id:ID、email:s、role:Role、status:AccountStatus、nickname:s、phone:s/null。Profile = nickname:s、phone:s/null。Credentials = email:s、password:s、captchaId:s、captchaCode:s。邮箱去空白转小写，注册密码 8–64 个 UTF-8 字节，昵称 1–32 字，初始昵称取邮箱前缀前 32 字。Session = token:s、expiresAt:time、user:User。

| 方法与路径 | 权限 | 输入 | data |
|---|---|---|---|
| GET /api/auth/captcha | 公开 | 无 | captchaId:s、image:s（PNG data URL）、expiresIn:i（秒） |
| POST /api/auth/register | 公开 | Credentials | User，注册后再登录 |
| POST /api/auth/login | 公开 | Credentials | Session，仅 USER |
| POST /api/admin/auth/login | 公开 | Credentials | Session，仅 ADMIN |
| POST /api/auth/logout | 登录 | 无 | null |
| GET /api/users/me | 登录 | 无 | User |
| PUT /api/users/me | 登录 | Profile | User |
| GET /api/admin/users | 管理 | P、keyword?:s、status?:AccountStatus | Page<User>，仅普通账号 |
| PATCH /api/admin/users/{id} | 管理 | nickname?:s、phone?:s/null、status?:AccountStatus，至少一项 | User，仅普通账号 |

一次验证码仅用一次，失效或认证失败后刷新。验证码有效 120 秒，会话 7200 秒，Token 存 sessionStorage，不写 URL。

## M2 · 分类、商品、收藏

- CategoryInput = name:s、sort:i。Category = id:ID + CategoryInput。ProductStatus = ON_SALE / OFF_SALE。
- SkuInput = id?:ID、color:s、model:s、price:money、stock:i。新增省略 id，修改保留原 id，组合不可原地改名，改规格按移除后新增。Sku 为 id 必填的 SkuInput。至少一个规格，价格正、库存非负。
- ProductInput = categoryId:ID、name:s、description:s（纯文本）、cover:s、images:s[]、recommended:b、status:ProductStatus、skus:SkuInput[]。图片为站内 /uploads/ 相对路径。更新传完整集合，缺失的旧规格停用，重新添加同组合恢复原 ID。
- Card = id:ID、name:s、categoryId:ID、categoryName:s、cover:s、minPrice:money、status:ProductStatus、recommended:b。Detail = Card + description:s、images:s[]、skus:Sku[]。minPrice 为有效规格最低价。Filter = P、keyword?:s、categoryId?:ID、minPrice?:money、maxPrice?:money。价格区间按 minPrice 闭区间过滤。
- 公开查询只返回上架未删除商品。收藏列表保留下架或已逻辑删除的卡片，状态为 OFF_SALE，可取消。单个上下架传单元素数组，批量操作整体成功或整体失败。

| 方法与路径 | 权限 | 输入 | data |
|---|---|---|---|
| GET /api/home | 公开 | 无 | banners:Card[]（推荐前 5）、products:Card[]（最新 12） |
| GET /api/categories | 公开 | 无 | Category[] |
| GET /api/products | 公开 | Filter | Page<Card> |
| GET /api/products/{id} | 公开 | 无 | Detail |
| GET /api/admin/categories | 管理 | P、keyword?:s | Page<Category> |
| GET /api/admin/categories/{id} | 管理 | 无 | Category |
| POST /api/admin/categories | 管理 | CategoryInput | Category |
| PUT /api/admin/categories/{id} | 管理 | CategoryInput | Category |
| DELETE /api/admin/categories/{id} | 管理 | 无 | null |
| GET /api/admin/products | 管理 | Filter、status?:ProductStatus | Page<Card> |
| GET /api/admin/products/{id} | 管理 | 无 | Detail |
| POST /api/admin/products | 管理 | ProductInput | Detail |
| PUT /api/admin/products/{id} | 管理 | ProductInput | Detail |
| PATCH /api/admin/products/status | 管理 | ids:ID[] 非空、status:ProductStatus | updated:i（实际改变数） |
| DELETE /api/admin/products/{id} | 管理 | 无 | null，逻辑删除并下架 |
| POST /api/admin/files/images | 管理 | multipart/form-data，file 单个 JPEG/PNG/WebP，≤5 MiB | url:s |
| GET /api/favorites | 用户 | P | Page<Card> |
| GET /api/favorites/{productId} | 用户 | 无 | favorited:b |
| PUT /api/favorites/{productId} | 用户 | 无 | favorited:b 为 true |
| DELETE /api/favorites/{productId} | 用户 | 无 | favorited:b 为 false |

上传校验实际格式，随机重命名。GET /uploads/{filename} 公开返回图片二进制，仅允许访问上传目录内生成的文件。

## M3 · 购物车、结算与订单

CartItem = id:ID、productId:ID、skuId:ID、name:s、cover:s、color:s、model:s、price:money、stock:i、quantity:i、selected:b、available:b。available 表示商品在售、规格有效且库存足量。Change = id:ID、quantity?:i、selected?:b，数量与勾选至少一项。数量均为正整数。加购默认选中，同 SKU 合并。批量更新不可重复 ID，整批校验归属。

| 方法与路径 | 权限 | 输入 | data |
|---|---|---|---|
| GET /api/cart/items | 用户 | 无 | CartItem[] |
| POST /api/cart/items | 用户 | skuId:ID、quantity:i | CartItem |
| PATCH /api/cart/items/{id} | 用户 | Change 去掉 id | CartItem |
| PATCH /api/cart/items | 用户 | items:Change[] 非空 | CartItem[]（更新后完整列表） |
| DELETE /api/cart/items/{id} | 用户 | 无 | null |
| DELETE /api/cart/items | 用户 | 查询串 confirm=true 必填，清空本人全部 | null |

- Selection 二选一。直接购买传 source:"DIRECT"、skuId:ID、quantity:i。购物车传 source:"CART"、cartItemIds:ID[]，仅本人选中项，非空且无重复。后端重新读取数量。Shipping = receiver:s、phone:s、address:s，均非空。
- Line = skuId:ID、productName:s、categoryId:ID、categoryName:s、color:s、model:s、unitPrice:money、quantity:i、subtotal:money。Quote = items:Line[]、amount:money，合计等于各行小计之和，无额外费用。
- Submit = Selection + Shipping + requestId:s（客户端 UUID）、expectedItems:Expected[]。Expected = skuId:ID、quantity:i、unitPrice:money，来自预览。提交按库中数据比对规格、数量、价格，变化须重新预览。客户端重试沿用同一个 requestId，同一用户同一标识已成功则返回原订单，不二次扣库或要求购物车仍存在。新结算生成新标识。
- State = PENDING_PAYMENT（待付款）、PENDING_SHIPMENT（待发货）、SHIPPED（待收货）、COMPLETED（已完成）、CANCELLED（已取消）。Summary = id:ID、orderNo:s、userId:ID、status:State、amount:money、createdAt:time。Order = Summary + Shipping + items:Line[]、paidAt:time/null、shippedAt:time/null、completedAt:time/null、cancelledAt:time/null。路径 id 为订单主键，orderNo 仅用于展示与检索。

| 方法与路径 | 权限 | 输入 | data |
|---|---|---|---|
| POST /api/orders/preview | 用户 | Selection | Quote，不扣库 |
| POST /api/orders | 用户 | Submit | Order，待付款 |
| GET /api/orders | 用户 | P、status?:State | Page<Summary> |
| GET /api/orders/{id} | 用户 | 无 | Order |
| POST /api/orders/{id}/pay | 用户 | 无 | Order，待付款→待发货 |
| POST /api/orders/{id}/cancel | 用户 | 无 | Order，待付款→已取消 |
| POST /api/orders/{id}/receive | 用户 | 无 | Order，待收货→已完成 |
| GET /api/admin/orders | 管理 | P、status?:State、orderNo?:s（精确） | Page<Summary> |
| GET /api/admin/orders/{id} | 管理 | 无 | Order |
| POST /api/admin/orders/{id}/ship | 管理 | 无 | Order，待发货→待收货 |
| POST /api/admin/orders/{id}/cancel | 管理 | 无 | Order，待付款→已取消 |
| GET /api/admin/statistics/monthly-sales | 管理 | year:i 四位年 | {month:i,quantity:i}[]，按 1–12 月补零 |
| GET /api/admin/statistics/category-orders | 管理 | year:i 四位年 | {categoryId:ID,categoryName:s,orderCount:i,ratio:number}[] |

两图按 [规格中的支付时间与分类口径](SPEC.md)。ratio 为 0–1 小数，保留四位，展示时转百分比。无成交分类返回空数组。

## 报文示例（虚构，供双端对齐）

POST /api/orders/preview 请求和 HTTP 200 响应依次为

```json
{"source":"CART","cartItemIds":["81"]}
```

```json
{"code":0,"message":"成功","data":{"items":[{"skuId":"32","productName":"机械键盘","categoryId":"3","categoryName":"键盘","color":"白","model":"87键","unitPrice":"129.00","quantity":2,"subtotal":"258.00"}],"amount":"258.00"}}
```

POST /api/orders 请求及库存不足时 HTTP 409 响应

```json
{"source":"CART","cartItemIds":["81"],"requestId":"da17aa22-1dfa-48da-8b46-72a5926e77f1","expectedItems":[{"skuId":"32","quantity":2,"unitPrice":"129.00"}],"receiver":"演示用户","phone":"00000000000","address":"示例校区自提点"}
```

```json
{"code":40903,"message":"库存不足","data":null}
```

GET /api/products?keyword=键盘&page=1&size=20 的 HTTP 200 响应

```json
{"code":0,"message":"成功","data":{"records":[{"id":"8","name":"机械键盘","categoryId":"3","categoryName":"键盘","cover":"/uploads/demo.png","minPrice":"129.00","status":"ON_SALE","recommended":true}],"page":1,"size":20,"total":1}}
```
