# 校园数码商城

一套单商户数码商城，覆盖购物前台与管理后台。M1–M3 已提供认证、用户、商品、收藏、购物车、订单和统计共 48 个接口及公开图片。共同验收进度见[里程碑](docs/MILESTONES.md)、[后端记录](tests/backend/M4.md)和[前端记录](tests/frontend/M4.md)。

## 自选扩展 E1 / E2 · AI 导购助手

[开发与学习计划](docs/E1-AI-ASSISTANT.md) · [任务单](docs/tickets/E1-ai-assistant.md) · [接口](docs/API.md#e1) · [E1.1 实测记录](tests/E1/E1.1.md)

前后端都需运行包含 E2 的版本。按下方常规启动流程进入首页、商品列表或详情，打开右下角「AI 导购」。游客与登录用户都可使用。默认使用离线规则，本地 MySQL 与 Redis 仍需运行。见 [E1.2 协议测试](tests/E1/E1.2.md) 与 [E1.3 联调记录](tests/E1/E1.3.md)。

离线演示可依次输入「200 元以内的耳机」「黑色的呢？」「第二款多少钱？」。若有两件匹配商品，点第二张黑色卡片进入详情，再问「这款还有白色吗？」。卡片标价对应匹配规格，成交以结算报价为准。Enter 发送，Shift+Enter 换行，Esc 关闭。最近十轮保存在内存，刷新、清空或切换身份会清除。

| 根目录 .env 配置项 | 默认值 | 用途 |
|---|---|---|
| AI_ENABLED | false | 仅明确启用后才允许外发，修改后需重启对应后端 |
| AI_BASE_URL | 空 | 硅基流动使用 https://api.siliconflow.cn/v1，程序追加 /chat/completions |
| AI_MODEL | 空 | deepseek-ai/DeepSeek-V4.1-Flash |
| AI_API_KEY | 空 | 只填在本机 .env，禁止写入源码、日志及测试记录 |
| AI_TIMEOUT_MS | 8000 | 每次最多 8 秒，连接上限 2 秒，两阶段总等待预算 12 秒 |
| AI_RATE_LIMIT_PER_MINUTE | 20 | 单连接来源 IP 每 60 秒额度 |

启用后可能外发本轮问题、分类、精简条件，以及第二阶段的候选规格短句和使用偏好。请勿输入隐私。每轮最多两次，模型并发最多两次，网页等待 18 秒。mode 表示意图来源，answerMode 表示解释依据是否由模型挑选。价格和库存由 Java 查库，限流存储故障时禁外发并使用内存限流。日常建议保持关闭，验收计数不限制日常使用。

### 试用 E2

1. 两端启动后，问“两百以内的黑色耳机”，选两张卡点击对比，再问“第二款多少钱”。也可以直接问“S5 和 S9 哪个好”。点击卡片定位实际 SKU。
2. 学习、通勤、办公、游戏以及功能筛选需要商品有资料。原种子只有占位介绍。可选演示脚本仅供测试库，使用虚构参数，保留非原始描述。先核实所连库，在仓库根目录使用 mysql 客户端连接目标测试库，在同一连接分步执行。默认仅预览，确认候选后才运行 apply。执行后刷新商品页面。

```sql
SELECT DATABASE();
SOURCE database/migrations/004-assistant.sql
SET @e2_action='apply';
SOURCE database/migrations/004-assistant.sql
```

如需撤销演示资料，在同一测试库执行 `SOURCE database/migrations/004-assistant-rollback.sql`。仅回退仍精确匹配的演示文案。未集成自动迁移，旧库不会自动改变。

3. 试“100以内黑色降噪耳机”，点击放宽预算的建议，再用条件标签取消颜色。试“图书馆学习耳机”，查看卡片证据。页面刷新或身份切换清空会话。

详见 [E2 设计](docs/E2-AI-ASSISTANT.md)、[接口](docs/API.md)、[验证记录](tests/E2/E2.md)。

下例使用常规后端端口，隔离环境请替换为实际端口。Windows 上请勿在运行中的 JAR 所在目录直接重新 package，应使用独立构建目录。请在对应 codes/backend 目录启动 Java，图片目录相对其工作目录解析。

```powershell
$uri = 'http://127.0.0.1:8080/api/assistant/chat'
function Invoke-MallGuide([string]$Question, $Context, $Item) {
    $body = @{ message = $Question }
    if ($Context) { $body.context = $Context }
    if ($Item) {
        $body.currentProductId = $Item.id
        $body.currentSkuId = $Item.skuId
    }
    $bytes = [Text.Encoding]::UTF8.GetBytes(($body | ConvertTo-Json -Depth 8))
    (Invoke-RestMethod -Method Post -Uri $uri -ContentType 'application/json; charset=utf-8' -Body $bytes).data
}
$first = Invoke-MallGuide '200 元以内的耳机'
$black = Invoke-MallGuide '黑色的呢' $first.context
$black.products | Format-Table name,color,model,price,stock
if ($black.products.Count -ge 2) {
    $price = Invoke-MallGuide '第二款多少钱' $black.context
    $price.answer
    $white = Invoke-MallGuide '这款还有白色吗' $price.context $black.products[1]
    $white.answer
    (Invoke-MallGuide '这款支持主动降噪吗' $white.context).answer
}
```

## 开发入口

1. 阅读 [协作规则](AGENTS.md)、[技术规格](docs/SPEC.md) 和 [接口契约](docs/API.md)。
2. 从 [里程碑](docs/MILESTONES.md) 进入当前阶段，前后端可并行开发。按 [开源来源](docs/REFERENCES.md) 核实复用范围。
3. 通过浏览器和 Postman 验证同一笔订单的购买、发货、收货和统计。课程答题纸保留在本地，由本人完成。

## 本机启动顺序

实测 JDK 17.0.19、Maven 3.9.4、Docker Engine 28.5.1、Compose 2.40.3。前端需要 Node.js 和 npm。先核对缓存与 Docker 存储，已有服务运行时无需重复启动。

1. 仅当根目录缺少 `.env` 时，从 `.env.example` 复制并填入独立随机值。建议各空值分别使用 32 随机字节转 64 位十六进制，不加引号。禁止提交真实凭据。Java 从 codes/backend 启动时直接加载根目录配置。
2. 后端在根目录确认项目名与端口没有被其他项目占用，运行 `docker compose -p campus-mall up -d --wait`，用 `docker compose -p campus-mall ps` 检查 MySQL 和 Redis 就绪。仅绑定回环地址的 13306、16379，数据在项目 docker-data/mysql、docker-data/redis。首次空目录依次执行 schema、seed、002-products、002-products-seed、003-trading、003-trading-seed 六份 SQL。已有 M1 数据目录见下方升级步骤。
3. 按下方 PowerShell 命令构建并启动后端。访问 http://127.0.0.1:8080/api/auth/captcha 检查 JSON 与 PNG。普通用户自行注册。首次无管理员时按 `ADMIN_EMAIL`、`ADMIN_PASSWORD` 创建，已有管理员不会随配置变动重置。禁用示例用户仅供筛选。
4. 在 codes/frontend 运行 `npm ci` 和 `npm run dev`，访问 http://localhost:5173/ 或 http://localhost:5173/admin/login 。开发代理转发 /api 和 /uploads 到后端。
5. 联调结束后各端只停止自己的应用，后端在根目录执行 `docker compose -p campus-mall stop mysql redis` 保留数据。

### 后端构建与运行

从项目根目录执行，先确保 Maven 仓库位于非 C 盘，MySQL 和 Redis 均已健康。集成测试使用本项目真实服务，测试注册事务回滚。

```powershell
New-Item -ItemType Directory -Force -Path .\tmp | Out-Null
$env:TEMP = $env:TMP = "$PWD\tmp"
$env:JAVA_TOOL_OPTIONS = "-XX:-UsePerfData -Djava.io.tmpdir=$env:TEMP -Dfile.encoding=UTF-8 -Djava.awt.headless=true"
Set-Location codes/backend
mvn package
if ($LASTEXITCODE -eq 0) { java -jar target/mall-1.0.0.jar }
```

仅测试用 `mvn test`。首次下载依赖需配置可用的 HTTPS Maven 仓库。本机实际命令和 Postman 集合说明见[后端交接](tests/backend/M1.md)。M4 已验证隔离空库安装和原库保留数据重启。

### M2 商品与收藏

[后端验证](tests/backend/M2.md) · [前端验证](tests/frontend/M2.md)。Java 从 codes/backend 启动，在根目录 uploads 生成缺失的 24 张演示图，保留已有文件。真实上传也保存在该目录，迁移时须连同数据库一起保留。

仅从 M1 升级时，在项目根目录核实 D 盘挂载并确认尚无业务商品数据。Compose 配置更新后重建本项目 MySQL 容器，已有库不会自动执行初始化文件，手动按序运行以下命令。第二条失败时先排查，勿继续导入种子。

```powershell
docker compose -p campus-mall up -d --no-deps --force-recreate --wait mysql
docker compose -p campus-mall exec -T mysql sh -c 'MYSQL_PWD=$MYSQL_PASSWORD mysql -ucampus campus_mall < /docker-entrypoint-initdb.d/03-products.sql'
docker compose -p campus-mall exec -T mysql sh -c 'MYSQL_PWD=$MYSQL_PASSWORD mysql -ucampus campus_mall < /docker-entrypoint-initdb.d/04-products-seed.sql'
```

仅 database/migrations 直属 SQL 放行版本管理，备份禁止放在该目录。

### M3 购物车、订单与统计

[后端验证](tests/backend/M3.md) · [前端验证](tests/frontend/M3.md)。从已有 M2 库升级时，先确认原数据目录和 M1 演示用户仍在。在根目录依次执行，任一步失败先停止排查。重建本项目 MySQL 会短暂中断数据库连接。

```powershell
docker compose -p campus-mall up -d --no-deps --wait mysql
docker compose -p campus-mall exec -T mysql sh -c 'MYSQL_PWD=$MYSQL_PASSWORD mysql -ucampus campus_mall < /docker-entrypoint-initdb.d/05-trading.sql'
docker compose -p campus-mall exec -T mysql sh -c 'MYSQL_PWD=$MYSQL_PASSWORD mysql -ucampus campus_mall < /docker-entrypoint-initdb.d/06-trading-seed.sql'
```

05 创建购物车、订单和明细表。06 为普通示例用户添加 2025、2026 年已完成的脱敏订单，不扣原有库存，并添加「并发测试耳机」单库存规格。并发验证后取消待付款测试单即可恢复库存。全新数据目录由 MySQL 按挂载编号初始化，M4 已实测通过。

### M4 隔离验收复现

测试会新增账号、图片及订单，性能脚本另加 1000 件商品。仅在隔离环境执行。确认项目 tmp 在 D 盘，先按上文设置 TEMP、TMP、JAVA_TOOL_OPTIONS，以下在独立 PowerShell 窗口从仓库根目录运行。首次空目录执行六份 SQL，已存在 docker-data/m4 时复用数据。不要删除数据目录来重测。

```powershell
docker compose -p campus-mall -f compose.yaml -f tests/backend/compose.m4.yaml up -d --no-deps --pull never --wait mysql-m4 redis-m4
if ($LASTEXITCODE) { throw "隔离服务启动失败" }
$env:SPRING_DATASOURCE_URL = 'jdbc:mysql://127.0.0.1:23306/campus_mall?connectionTimeZone=Asia/Shanghai&allowPublicKeyRetrieval=true&sslMode=DISABLED'
$env:SPRING_DATA_REDIS_PORT = '26379'
$env:SERVER_PORT = '18080'
$env:SPRING_CONFIG_ADDITIONAL_LOCATION = "file:$($PWD.Path.Replace('\','/'))/.env[.properties]"
mvn -o -B -ntp -f codes/backend/pom.xml package
if ($LASTEXITCODE) { throw "构建失败" }
$jar = (Resolve-Path codes/backend/target/mall-1.0.0.jar).Path
New-Item -ItemType Directory -Force tmp/m4/codes/backend | Out-Null
Set-Location tmp/m4/codes/backend
java -jar $jar
```

本机已有 Maven 离线缓存。启动后从另一个根目录窗口核对 18080 和隔离库连接。Python 3.13、Node 24、Newman 6.2.1，NODE_PATH 指向本机 tmp/postman/node_modules。执行 python -B tests/backend/m4.py 和 python -B tests/backend/m4_perf.py，详见[测试条件与结果](tests/backend/M4.md)。仅在隔离 Java 窗口 Ctrl+C 后关闭该窗口，根目录执行以下命令保留数据。Compose 2.40.3 的 stop 不支持 --no-deps。

```powershell
docker compose -p campus-mall -f compose.yaml -f tests/backend/compose.m4.yaml stop mysql-m4 redis-m4
```
