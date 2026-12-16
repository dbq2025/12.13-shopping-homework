# HTTP 接口契约 v1

课程接口 v1，另含独立增量 E1。表中路径已含 /api。GET 参数为查询串，{id} 或 {productId} 为路径 ID，其余默认 JSON 请求体。无表示不传。公开无需登录，登录允许 USER、ADMIN，用户仅 USER 本人，管理仅 ADMIN。保护接口传 `Authorization: Bearer <JWT>`。禁止通过请求指定本人 ID 或注册角色。

## 通用类型

- s 为字符串，i 为 JSON 整数，b 为布尔值，ID 为十进制正整数字符串，money 为两位小数字符串（元），time 为带 +08:00 偏移的 ISO 8601 时间。T[] 表示数组。字段默认必填，? 表示请求可省略，T/null 表示响应可能为空。A + B 表示平铺合并字段。
- P 为 page?:i 从 1 开始默认 1、size?:i 默认 20 上限 100。Page<T> 为 records:T[]、total:i、page:i、size:i。无数据 records 为空。分页默认 id 降序，分类按 sort、id 升序。keyword:s 为去空白后的名称包含匹配，用户匹配邮箱或昵称。
- HTTP 200 成功，JSON 外层固定 code:i=0、message:s、data:表中返回类型。无数据的操作 data 为 null。错误 data 为 null，message 用于展示。401 清理当前会话回对应登录页，403 显示无权访问。
- 400 为 40001 参数错误、40002 验证码无效。401 为 40101 凭据不匹配、40102 Token 缺失或失效。403 为 40301 角色不足、40302 账号禁用。404 为 40401 不存在或非本人资源。409 为 40901 重复或被引用、40902 商品或规格不可售、40903 库存不足、40904 状态冲突、40905 结算内容变化。413 为 41301 文件过大。500 为 50001 系统异常。

- E1 增量错误码：HTTP 429 为 42901 导购请求过于频繁，HTTP 503 为 50301 导购商品数据暂时不可用。两者 data 均为 null。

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

<a id="e1"></a>
## E1 · AI 导购助手（含 E2 扩展）

独立公开 **POST /api/assistant/chat**，无需 JWT，不读取登录身份。请求 JSON，一次返回完整 Result。原有 48 个业务接口不变。

E2 导购请求不附加登录令牌，等待上限 18 秒，不自动重试。失败不写入上下文，手动重试复用当轮问题、上下文和详情选择。点击卡片后按详情接口返回的 SKU 列表核对归属与库存，非法或失效规格提示并回退。详情页手动换规格同步已有 skuId 查询参数。价格和库存以实时查询为准。

- mode 为 MODEL 表示模型意图已通过校验并参与本轮处理。LOCAL 表示使用本地规则，包括关闭外发、缺配置、Redis 故障、并发满、上游错误、超时或模型结果无效。两种模式都由后端查库、生成回答，均可能返回澄清。上游 429 降级后仍为 HTTP 200，本站限流才返回 42901。上游正文与错误细节不下发。

- 请求 `message:s、context?:Context、currentProductId?:ID、currentSkuId?:ID、compareReferences?:Reference[2]`。消息 strip 后 1–300 个 Java 字符。当前 SKU 必须同时给出当前商品。首次发送 `{"message":"200 元以内的耳机"}`，后续将上一轮 data.context 原样回传。详情页同时传入页面实时选择的商品和 SKU。
- 响应 data 为 `answer:s、mode:LOCAL/MODEL、intent:Intent、products:AssistantProduct[]、context:Context、answerMode:TEMPLATE/MODEL、suggestions:s[]、comparison:Comparison/null`。answer 为纯文本。商品卡片含 `id:ID、name:s、categoryId:ID、categoryName:s、cover:s、skuId:ID、color:s、model:s、price:money、stock:i、reasons:s[]`。价格属于匹配 SKU，不是 M2 Card.minPrice。详情链接由前端构造 `/products/{id}?skuId={skuId}`。
- Reference 为 `productId:ID、skuId:ID`。Context 为六个可空筛选字段 `categoryId:ID、keyword:s、minPrice:money、maxPrice:money、color:s、model:s` 加上 `references:Reference[]、focus:Reference/null、attributes?:Attribute[]、scenario?:Scenario/null、sort?:Sort`。references 必传，0–3 项，记录最近一次搜索或筛选顺序。focus 记录咨询目标。初始筛选和 focus 为空，references 为 []。文本筛选字段最长 64，金额非负、最多 10 位整数和两位小数，ID 在正 long 范围。上下文不承载价格或库存事实。
- 40001 包括空消息、超长、格式错误、无商品的当前 SKU、非法 ID 或传入价格区间倒置。新问题无法理解、引用失效、无结果、资料不足均正常返回 200/0。限流默认每连接 IP 每 60 秒 20 次，超限 42901，商品数据不可用 50301。

| Intent | 读取与更新 | 保留和清空 | 卡片 |
|---|---|---|---|
| SEARCH | 按本轮品类或商品名称、编号重建条件，写新 references | 清除旧筛选、旧引用及 focus，首次补齐品类时继承待定条件 | 0–3 |
| REFINE | 读取旧筛选，覆盖明确更改项，重查并写 references | 其余继承，清空 focus | 0–3 |
| PRICE | 定位商品与规格，查现价，更新 focus | 原筛选和 references 不变 | 有货 1，否则 0 |
| STOCK | 定位商品，用本轮颜色或型号查规格，匹配后更新 focus | 无匹配保留原状态，原筛选和 references 不变 | 有货 1，否则 0 |
| DETAIL | 按定位目标查描述，更新 focus | 原筛选和 references 不变 | 0 |
| COMPARE | 选择两件同类有货规格，重新查询并生成 comparison | 原筛选、references 和 focus 不变 | 2 |
| CLARIFY | 序号越界、歧义或矛盾时请求补充 | 缺品类时保留已给条件，已失效目标清空 focus | 0 |
| UNSUPPORTED | 不执行交易等非导购请求 | 原状态不变 | 0 |

1. SEARCH 换品类或换商品时仅使用本轮重新明确的条件。REFINE 改预算重建上下界，“预算不限”“不限颜色”“不限型号”“不限名称”清空对应项。无匹配保留新条件，references 清空。上下文只在同一浏览器会话保存，清空、刷新或换身份时省略。
2. 咨询目标按本轮明示名称或序号 → 当前详情商品 → focus → 唯一推荐定位，冲突或不唯一时澄清。重新校验在售、未删除、启用规格和归属。切换商品不继承前一商品 SKU。明确新规格时在目标商品内重新匹配，不继承冲突的颜色或型号。否则按指代卡片、当前页面或 focus 使用对应规格，只有商品 ID 时取最低价有货规格。允许说明缺货，不发缺货卡片。
3. 例子：先问“200 元以内的耳机”，再问“黑色的呢”生成新列表。问“第二款多少钱”读取 references[1]，单卡回答不重排列表。打开详情问“这款还有白色吗”以页面商品查询白色，并保留原列表及黑色筛选。问“支持主动降噪吗”仅引用匹配描述，资料不足明确无法确认。
4. keyword 仅由后端从原文中的引号或书名号商品名、S 系列编号或在售完整名称提取，追问可继承。只匹配 product.name，参数绑定 LOCATE，不解释 % 和 _，编号额外要求完整边界。分类、价格和规格在同一有货 SKU 上过滤，每个商品取最低价规格（EXPENSIVE 取最高价），同价按 SKU ID。名称精确优先，然后应用 E2 排序，至多 3 件。
5. 分类不能单独定位商品。序号需带款、个、件或张，明确商品与序号冲突时澄清。找现货用 SEARCH，查指定单品用 STOCK。有明确预算要求但未能提取金额时澄清，明确取消预算除外。
6. “有没有支持主动降噪的耳机”走 SEARCH。先以受限属性匹配描述中的明确肯定句，再取前三款。无可靠证据时不发卡片并说明无法确认。属性筛选随条件继承。单品 DETAIL 可引用否定原文，不生成支持结论。

### E2 · 筛选、对比与解释

- 旧请求可省略新增字段。attributes 默认 []，最多 5 项且不可重复，取 ANC、BLUETOOTH、BATTERY_LIFE、SILENT、REFRESH_RATE。功能筛选要求全部有证据，按品类参数短句匹配。scenario 取 STUDY、OFFICE、GAME、COMMUTE 或 null，是排序偏好。sort 默认 RECOMMENDED，依次优先用途、推荐标记、资料可用性（非关键词搜索）、价格、ID。CHEAP 和 EXPENSIVE 分别按价格升降序，同价按商品 ID。
- 追问增加属性取并集，“不要求主动降噪”移除单项，“不限功能”“不限用途”“默认排序”分别重置。“便宜一点”“贵一点”参考 focus 或首张推荐的实时价格，收紧原价格区间。首次只给预算或用途时保留条件并请求品类。同品类追加条件可进入 REFINE。“换成键盘”重新搜索。
- compareReferences 必须刚好两项，元素同 Reference。可直接发送 `{"message":"对比选中的两款","compareReferences":[{"productId":"5","skuId":"9"},{"productId":"9","skuId":"17"}]}`，编号仅示意。显式选卡优先，文本可用两个 S 编号、两个列表序号、当前详情与一个序号。按编号单独查询时默认各自最低价有货规格，精确比价用选卡。无效、重复、跨品类或缺货先澄清。comparison 仅成功对比时非空，含 difference（非负 money 绝对差额）和 rows（每行三个字符串，依次为项目、左值、右值）。对比按 products 顺序显示，未提供的参数不推断。
- suggestions 为可直接作为下一轮 message 的纯文本数组。无结果时至多三项单条件调整，只在重新检索有结果时提供，不改当前条件。品类澄清另可给四个常用品类。reasons 是公开规格摘要。answerMode=MODEL 代表第二阶段选择的证据已过校验，Java 按模板渲染，TEMPLATE 表示没有使用第二阶段结果。mode 单独记录意图来源，所以 LOCAL + MODEL 也可能出现。客户端中止等待不会保证撤回已发出的上游调用。
- 非法枚举、重复属性、错误对比数组长度或 ID 返回 40001。失效引用和资料缺失正常返回 200/0。其余错误码、匿名访问、单次完整响应与 E1 一致。

## E3.1 · 离线公共客服

公开 `POST /api/support/faq`，仅此新增路径与方法跳过 JWT。JSON 只传 message:s（去首尾空白后 1–300 字）、topicId?:s（上一有效知识编号，初次省略，未知忽略）。例如 `{"message":"订单怎么取消"}`。不接受身份、订单、模型参数。按连接 IP 每 60 秒默认 20 次，独立于导购，Redis 故障回退进程计数。

成功沿用 Result，data 含 answer:s 纯文本、intent:FAQ / CLARIFY / ORDER_REQUIRED / GUIDE / UNSUPPORTED、topicId:s/null、evidence:{id:s,title:s}[]（仅实际引用）、suggestions:s[]（至多三条）、action:LOGIN / CART / ORDERS / GUIDE / null、mode:LOCAL。具体订单只指路。无依据和澄清也返回 200/0。失败不更新主题。格式错误 400/40001，超限 429/42902，知识不可用 503/50302，data 均为 null。

## E3.2 · 本人订单咨询

**POST /api/support/orders/{id}/ask**，仅 USER，必须携带登录令牌。路径为订单主键 ID。JSON 请求只接受 message:s（去首尾空白后 1–300 字），不接受查询参数。每轮按当前登录用户重新查询本人订单，只读，不执行交易。按用户独立限流，每 60 秒 20 次。

成功沿用公共客服响应结构，intent 为 ORDER_STATUS / ORDER_AMOUNT / ORDER_TIME / ORDER_ACTION / CLARIFY / UNSUPPORTED，topicId 固定 null，action 为 ORDER_DETAIL（当前已核验订单详情）或 null，mode 为 LOCAL。增加 order:{id:ID,status:State,amount:money/null,events:Event[]}，仅金额咨询返回金额。Event 为 {type:CREATED / PAID / SHIPPED / COMPLETED / CANCELLED,time:time}，仅返回相关且已发生的事件。无依据和无法代办仍为 200/0。

格式错误 40001，未登录或失效 40102，角色不符 40301，禁用 40302，非本人及不存在统一 40401，超限 42902，订单或所需知识不可用 50302。认证基础设施异常沿用 50001，不降级为匿名。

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
