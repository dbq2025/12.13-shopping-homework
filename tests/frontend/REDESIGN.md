# 校园数码商城设计记录

## T1–T2 · 2026-12-14

导航采用包裹与学士帽结合的原创标志、分类线性 SVG 和站内搜索。品牌蓝 #245BD6，文字 #17243B。首屏只保留一个主要场景，自习桌替代旧渐变横幅。以真实品名作标题，缩短固定文案。桌面左右分栏，手机先看设备再看价格和操作。商品图片独立留白，避免重复套卡。热点用蓝白选中状态，动效遵循减少动态效果偏好。

- HeaderCom 搜索通过 /products?keyword= 进入原有列表。FrontLayout 对列表查询变化重新挂载，ProductList 与 ProductFilter 读取首个搜索条件。API 与身份守卫不变。
- StudyDesk 只展示真实推荐，手动轮播，按钮、方向键和指示点可访问全部推荐，方便投影时停留讲解。同分类热点顺序切换。未映射封面、新分类、场景加载失败时显示真实封面。推荐为空时不渲染轮播。
- ProductCard 用于首页、商品列表和收藏。失败先回退原图，再显示暂无图片。详情、购物车、编辑和上传仍保留原逻辑，后续按阶段处理。

## 开源设计参考

只参考设计思路，未复制上游代码、素材或引入依赖。下列链接固定到核对版本。

| 仓库与许可 | 参考文件 | 实际范围 |
|---|---|---|
| [Vercel Commerce](https://github.com/vercel/commerce) [MIT](https://github.com/vercel/commerce/blob/f7521d57d29f0eb3d23c1399cf9bb299d61fcd21/license.md) | [主次布局](https://github.com/vercel/commerce/blob/f7521d57d29f0eb3d23c1399cf9bb299d61fcd21/components/grid/three-items.tsx)、[商品图](https://github.com/vercel/commerce/blob/f7521d57d29f0eb3d23c1399cf9bb299d61fcd21/components/grid/tile.tsx) | T2 借鉴大图优先、商品留白与价格层级，改为 Vue 桌面热点和四列网格。T3 使用主图、缩略图和选中规格联动 |
| [Medusa Storefront](https://github.com/medusajs/nextjs-starter-medusa) [MIT](https://github.com/medusajs/nextjs-starter-medusa/blob/9818886f06e493cb2249733d114d339aa216ef00/LICENSE) | [购物车](https://github.com/medusajs/nextjs-starter-medusa/blob/9818886f06e493cb2249733d114d339aa216ef00/src/modules/cart/templates/index.tsx) | T4 采用桌面双栏和吸附摘要，窄屏顺序排列，金额来自已有报价接口 |
| [mall-admin-web](https://github.com/macrozheng/mall-admin-web) [Apache-2.0](https://github.com/macrozheng/mall-admin-web/blob/81fc17e5a19f452bd854b106a9d59fa1ed5c7eac/LICENSE) | [商品管理](https://github.com/macrozheng/mall-admin-web/blob/81fc17e5a19f452bd854b106a9d59fa1ed5c7eac/src/views/pms/product/index.vue)、[订单进度](https://github.com/macrozheng/mall-admin-web/blob/81fc17e5a19f452bd854b106a9d59fa1ed5c7eac/src/views/oms/order/orderDetail.vue) | T5 分离筛选和批量操作，订单进度基于已有时间字段 |

## 素材和映射

内置 ImageGen 原创展示示意素材，无品牌实拍或 SKU 颜色保证。原始 PNG 由工具自动存放于 C 盘 .codex/generated_images 下本会话目录。前端目录 src/assets/showcase/ 仅保留本地 WebP。Chrome Canvas 对原始场景编码为 desk0.webp（质量 0.87），将商品图集四列两行逐格导出为 items0–7.webp（384×400，质量 0.93）。场景高优先，商品图懒加载。

src/utils/showcase.ts 仅识别 /uploads/ 下 32 位小写十六进制文件名的 PNG，数值 1–24，对应初始化 SQL 路径。以 (编号 − 1) % 8 映射两组耳机、键盘、鼠标、显示器。按封面路径判断，复用相同种子路径的测试商品也显示同一张示意图。上传的新路径直接使用站内原图。不根据商品名、价格或库存推断外观，不修改接口、数据库和商品数据。

### 自习桌提示词

Generate a very wide 3:2 landscape premium product photograph, for a designer computer desk shop. Full bleed, no typography no labels no UI no words no logos. Elevated angled three-quarter view from slightly above, looking down onto a beautifully styled pastel powder blue desk surface against matching pale blue wall. All four objects fully framed, large with space around. At top center a sleek thin silver desktop monitor with a vibrant abstract cobalt blue and white silky sweeping wave wallpaper, thin bezel, silver stand. Foreground bottom center a white mechanical keyboard with a few cobalt blue keycaps, to its right a white mouse. To the left of keyboard a pair of large dark navy over ear headphones lying flat. Far right small stack of blue textbooks and slim pencil cup. A hint of green leaves at far right. Realistic editorial art direction, bright natural diagonal window sunlight from upper left, sophisticated soft contact shadows, crisp detail, brushed aluminum and tactile matte plastic. Left edge plain pale powder blue negative space fading to light blue. No humans, no computer tower, no cables. This is exclusively the photograph, no text overlays or graphics.

### 商品图集提示词

Landscape 3:2 clean product photography contact sheet of EXACTLY 8 separate isolated product photos in an invisible precise grid of FOUR columns by TWO rows of equal size. No dividers or seams. Pure seamless light cool gray (#f4f6f9) studio background throughout. Each product centered with generous padding within its rectangle, totally separate with soft small contact shadow, whole object visible. Top row from left to right: navy black over-ear headphones standing upright angled, black compact mechanical keyboard angled with cobalt escape key, graphite black wireless mouse at 3/4 angle, silver desktop monitor on stand with vivid blue wave abstract wallpaper. Bottom row left to right: white over ear headphones lying on their side, white compact mechanical keyboard with blue special keys angled, silver white wireless mouse angled, white desktop monitor on stand with abstract turquoise and lavender gradient wallpaper. All eight items rendered as beautiful premium industrial design studio product photos, NO captions, NO words, NO logos, no other objects. Correct grid with centers x 12.5%,37.5%,62.5%,87.5% y 25%,75%.

## T3–T5 · 2026-12-14

- T2 通过后移除自习桌标题的书本图标。ProductCard 价格整体禁止折行，名称单行省略。ProductImage 在卡片、画廊、购物车和管理列表共用。仅初始化路径支持黑白示意图，依据规格颜色选择同分类图，其他颜色沿用原始映射。上传图不变，编辑器始终读取原始地址。登录和注册复用书桌场景，无新增图片与依赖。
- 商品列表将关键词、价格、分类与页码写入 URL，收藏也保留页码。规格变化同时更新可选型号、库存、价格和购买数量。账户表单和错误页延续相同字体和留白。
- 购物车继续按分计算，提交只用后端报价。桌面右栏固定在滚动区内，1050px 以下改为单栏。订单明细按接口快照展示，不拼接当前商品图。时间线只显示已返回的时间，已取消订单采用提交和取消两个节点。
- 后台把商品、分类、订单和用户归入商城运营，统计入口单列。商品弹窗分为基本信息、图片、规格与库存。用户和分类沿用原有编辑及确认逻辑。统计内容留待 T6。

## T6–T8 · 2026-12-15

StatisticsPanel 统一年份控件、加载、错误重试、空态和口径说明。柱图标记每月件数，顶部列全年销量、峰值和有成交月份。分类环图按成交单数降序，右侧明细兼作图例，手机改为上下排列。中心只显示有成交的分类数，跨分类订单不重复累加为全站单量。沿用项目 ECharts 和既有统计接口，未引入其他依赖或第三方素材。

复用原品牌 SVG 作为站点图标。购物车数字框使用 #788DA9 轮廓和 32px 高度。键盘焦点使用学院蓝，系统减少动态效果时关闭图表动画、缩短页面动画。商品浏览每页按 API 默认的 20 条，翻页与越界处理共用该值，收藏保持 12 条。统计模块继续路由懒加载。
