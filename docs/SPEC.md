# 校园数码商城技术规格 v1

状态 ready-for-agent · 设计基线，未实现。业务以两门课原始要求为准，接口以 [API](API.md) 为准，验收按 [任务表](MILESTONES.md) 执行。

## 问题与方案

学生需要用一套可离线演示的单店系统完成前后端两门课程，练习从规格到验收的 AI 协作，控制额外开发时间。新建一个 Vue 工程和一个 Java 服务，复用 [低耦合开源模块](REFERENCES.md)，不沿用旧商城。课程要求涵盖两端业务、分层、SSMP、REST、JWT、Axios、ECharts 和可量化测试。校园数码主题、固定规格、模拟交易、具体表结构及下列指标为项目设计选择。

## 用户故事与验收映射

下列编号对应任务单。每项都需通过页面与接口验证。

1. 游客希望以邮箱、密码和图形验证码注册，以便获得普通用户账号。
2. 用户希望输入账号密码及验证码登录、退出，以便安全访问个人功能。
3. 管理员希望单独登录且后台拦截无权访问，以便保护管理操作。
4. 用户希望查看、修改个人资料，以便刷新后继续使用。
5. 管理员希望查询、编辑及停启普通账号，以便管理访问权限。
6. 管理员希望按名称分页查类型并增删改查，以便维护单级导航。
7. 管理员希望上传图片、编辑商品和各规格库存价格，以便发布与维护商品。
8. 管理员希望多条件分页检索、单个及批量上下架、删除商品，以便控制在售范围。
9. 游客希望浏览轮播、分类导航和商品列表，以便发现商品。
10. 游客希望按分类和关键词检索并查看详情，以便比较商品。
11. 买家希望切换颜色和型号查看价格库存，以便选择可售 SKU。
12. 用户希望查看收藏状态、收藏、取消并浏览列表，以便再次找到商品。
13. 用户希望添加商品、查购物车、修改数量、批量勾选、删除和清空，以便管理待购商品。
14. 用户希望直接购买或从选中购物车项结算，以便核对商品和金额。
15. 用户希望填写收货信息后提交订单，以便锁定库存和成交价。
16. 用户希望分页查看自己的订单、详情和状态，以便模拟付款、取消或确认收货。
17. 管理员希望分页筛查全站订单、查看明细、发货或取消待付款单，以便处理交易。
18. 管理员希望切换年份查看月销量，以便了解销量变化。
19. 管理员希望查看各类型的成交订单数与占比，以便比较分类表现。
20. 演示者希望重新启动后通过真实接口复现交易，以便核对数据和测试结果。

| 能力 | 游客 | USER | ADMIN | 验收 |
|---|---|---|---|---|
| 注册、分端登录、验证码 | 公开 | 公开 | 公开 | M1 · 1–3 |
| 本人资料、退出 | 无 | 本人 | 本人 | M1 · 2–4 |
| 用户管理 | 无 | 无 | 仅普通账号 | M1 · 5 |
| 分类、商品、上传和上下架管理 | 无 | 无 | 全站 | M2 · 6–8 |
| 首页、分类、搜索、详情 | 只读 | 只读 | 只读 | M2 · 9–11 |
| 收藏、购物车、下单及本人订单 | 无 | 本人 | 无 | M2 · 12，M3 · 13–16 |
| 管理订单、统计 | 无 | 无 | 全站 | M3 · 17–19 |
| 兼容性、性能、安全、重启 | 按角色回归 | 按角色回归 | 按角色回归 | M4 · 1–20 |

## 页面与架构

单个 Vue 3 + TypeScript + Vite 应用，npm 锁版本。页面层组织交互，组件层复用展示，路由层按登录与角色守卫，接口层用 Axios 附带 JWT 并统一处理错误。Pinia 维护当前会话、购物车、收藏状态，退出清空。前台浅色商品网格，突出图片、价格和购买操作。后台嵌套侧栏、筛选区、表格与弹窗。共用蓝色主色、按钮层级、校验提示、加载/空/失败重试状态。

| 页面路径 | 组件（按路径顺序） | 权限与用途 |
|---|---|---|
| /、/products、/products/:id | Home、ProductList、ProductDetail | 公开，轮播、搜索分页、详情选规格 |
| /register、/login、/admin/login | Register、Login、AdminLogin | 公开，注册或对应角色登录 |
| /profile | Profile | 已登录，个人资料 |
| /favorites、/cart、/checkout | Favorites、Cart、Checkout | USER，收藏、购物车、确认订单 |
| /orders、/orders/:id | Orders、OrderDetail | USER，本人订单，详情内支付/取消/收货 |
| /admin | AdminLayout | ADMIN，后台首页默认进入用户管理 |
| /admin/users、/admin/categories、/admin/products | UserAdmin、CategoryAdmin、ProductAdmin | ADMIN，列表及编辑弹窗 |
| /admin/orders、/admin/orders/:id | OrderAdmin、OrderAdminDetail | ADMIN，查询与订单处理 |
| /admin/statistics/sales、/admin/statistics/categories | MonthlySales、CategoryOrders | ADMIN，ECharts 年份联动柱图、环图 |
| /403、未匹配路径 | Forbidden、NotFound | 公开，权限或路径提示 |

HeaderCom、SidebarCom、表格、分页、表单弹窗、状态提示和上传基于 Element Plus。Props 传入数据，事件上报操作，插槽定制列。商品卡、规格选择、订单摘要、图表为业务组件。游客交易引导登录并保留站内返回地址。

Java 17 + Maven。Spring Boot 整合 Spring MVC 和 MyBatis-Plus。Controller 校验 DTO、按 API 返回 VO，Service 处理权限归属、订单事务与业务规则，Mapper 负责 CRUD、分页与 XML 联表聚合。通用层提供统一响应、全局业务/系统异常、参数校验、分页与跨域配置、文件重命名、MD5 文件摘要、JWT 和 Redis 工具。密码仅用 BCrypt。模块分为认证与用户、目录与图片、收藏与购物车、订单、统计。

Spring Security 校验 JWT 签名、期限、角色、Redis 会话和账号状态。验证码在 Redis 保存 2 分钟，校验一次即作废。登录有效期 2 小时，退出撤销当前会话，禁用撤销该账号全部会话。首页缓存 60 秒，商品、分类或库存变动提交后失效。库存及价格以 MySQL 为准。参数绑定、防止用户文本作为 HTML 执行、上传校验、错误不泄露内部信息。

## 数据模型

MySQL 8 InnoDB、utf8mb4。主键 id、关联 ID 用 BIGINT，资料表例外见下。金额 DECIMAL(12,2) 配合 BigDecimal，数量 INT，时间 DATETIME 按北京时间。默认非空，生命周期中尚未发生的时间可空。表内名称采用对应 API 字段的下划线形式。以下括号表示联合索引。

| 表 | 关键字段与约束 | 索引或关系 |
|---|---|---|
| sys_user | id、email、password_hash、role、status、created_at | email 规范化后唯一 |
| user_profile | user_id 主外键、nickname、phone 可空 | 用户 1:1，注册同步创建 |
| product_category | id、name、sort | name 唯一，有商品引用时拒绝删除 |
| product | id、category_id、name、description、cover、images JSON、recommended、status、deleted | 类型 1:N，(category_id,status,deleted,id) |
| product_sku | id、product_id、color、model、price、stock、active | 商品 1:N，(product_id,color,model) 唯一，价格正、库存非负 |
| cart_item | id、user_id、sku_id、quantity、selected | 用户与 SKU 多对多，(user_id,sku_id) 唯一，数量正 |
| favorite | id、user_id、product_id、created_at | 用户与商品多对多，(user_id,product_id) 唯一 |
| mall_order | id、order_no、user_id、request_id、amount、status、receiver、phone、address、created_at、paid_at、shipped_at、completed_at、cancelled_at | order_no 唯一，(user_id,request_id) 唯一，(user_id,status,created_at)、(status,paid_at) |
| order_item | id、order_id、sku_id、product_name、category_id、category_name、color、model、unit_price、quantity | 订单 1:N，索引 order_id、sku_id，分类为成交快照 |

按上述业务关系建立外键，快照分类标识不随目录变更，禁止级联删除历史交易。按第三范式拆分实体，收货和明细快照用于重现历史成交。商品逻辑删除，移除规格停用，已有购物车显示失效。

## 业务不变量

- 商品推荐仅从上架商品取。规格组合唯一。相同 SKU 加购合并，不同规格分行。重复收藏不新增。下架保留收藏和购物车，禁止购买。
- 直接购买独立于购物车。预览不占库存，提交按本人选项重新核价并校验上下架。用提交标识去重，事务内按 SKU ID 顺序条件扣库存，创建主单、明细和快照，仅移除本次购物车项。任一失败全部回滚。
- 待付款 → 模拟支付 → 待发货 → 管理员发货 → 待收货 → 用户确认 → 已完成。仅待付款可取消，状态条件更新与恢复库存同一事务，支付和取消仅一方成功。
- 按支付时间和北京时间自然年，计入待发货、待收货、已完成。月销量按明细数量求和，补齐 12 个月。类型统计按快照分类 ID 分组，每类按订单去重，显示该类最近成交的快照名称。跨类型订单各类各计一次，占比分母为各类计数之和，无数据展示空状态。两图来自订单与明细联表，独立 SQL 核对。

## 验证与课程证据

当前没有既有测试。优先通过真实浏览器路径验证行为，Postman 补充接口异常、角色和资源边界，数据库核对库存与聚合。两门课各按需求 15、设计 25、实现 30、测试 15、总结与文档 15 分归档工程证据。

功能、权限、数据一致性和真实测试证据是结项条件。以下样本规模和性能阈值为项目自定。M4 按统一条件完成一轮测量并记录优化效果，性能未达标时写明差距、原因和建议，可带记录结项。不得将超卖、越权、事务错误或缺测作为性能偏差放行。

- M1–M3 每项故事保留前后台测试项、步骤、预期、实际、通过与否。M4 核对全部必需路径通过，异常显示明确。20 个用户争 5 件库存，恰好 5 件成功，其余明确失败，无负库存。
- 本地生产构建覆盖 Chrome、Edge、Firefox，记录版本及 375、768、1366、1920 宽度。核心流程无操作遮挡，后台表格允许局部滚动。首页冷加载 5 次 LCP 中位目标 ≤ 2.5 秒，20 条数据就绪至渲染 ≤ 300 毫秒。
- 记录硬件、软件、数据量。1000 件模拟商品、10 并发，预热后各测 100 次，详情及分页 20 条 P95 目标分别 ≤ 300、500 毫秒。记录错误率、缓存、索引、分页优化前后效果。安全用例覆盖权限、令牌、密码、SQL 参数绑定和 XSS。记录模块边界及替换一个缓存实现所影响的模块数，目标仅通用缓存层。
- 设计验收保留双端分层图、原型、组件传参、路由、E-R、物理字段约束和接口表。实现验收记录版本、目录、各端 3–4 项关键技术的带注释代码位置。前端建议守卫、状态、请求、图表，后端建议认证、事务、联表、异常。留存 SQL、启动与页面/接口截图、引用和真实测试记录。仅提供技术材料，个人总结、贡献与报告由本人撰写。

## 运行边界

本地 JDK、Node 运行应用。Docker Desktop Compose 项目 campus-mall，仅绑定 127.0.0.1，mysql:8.0 使用 13306→3306、库 campus_mall，redis:7-alpine 使用 16379→6379。独立存储与演示数据。首次开发核实版本、端口和 D 盘存储，禁用全局清理。详见 [启动约定](../README.md)。

不做独立地址簿、轮播管理、复杂 RBAC、多级分类、真实支付物流邮件短信、营销、推荐算法、多商户、微服务、小程序、大规模压测或生产部署。
