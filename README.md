# 校园数码商城

一套单商户数码商城，覆盖购物前台与管理后台。M1 已提供认证、本人资料和普通用户管理的 9 个接口。共同验收进度见[里程碑](docs/MILESTONES.md)、[后端记录](tests/backend/M1.md)和[前端记录](tests/frontend/M1.md)。

## 开发入口

1. 阅读 [协作规则](AGENTS.md)、[技术规格](docs/SPEC.md) 和 [接口契约](docs/API.md)。
2. 从 [里程碑](docs/MILESTONES.md) 进入当前阶段，前后端可并行开发。按 [开源来源](docs/REFERENCES.md) 核实复用范围。
3. 通过浏览器和 Postman 验证同一笔订单的购买、发货、收货和统计。课程答题纸保留在本地，由本人完成。

## 本机启动顺序

实测 JDK 17.0.19、Maven 3.9.4、Docker Engine 28.5.1、Compose 2.40.3。前端需要 Node.js 和 npm。先核对缓存与 Docker 存储，已有服务运行时无需重复启动。

1. 仅当根目录缺少 `.env` 时，从 `.env.example` 复制并填入独立随机值。建议各空值分别使用 32 随机字节转 64 位十六进制，不加引号。禁止提交真实凭据。Java 从 codes/backend 启动时直接加载根目录配置。
2. 后端在根目录确认项目名与端口没有被其他项目占用，运行 `docker compose -p campus-mall up -d --wait`，用 `docker compose -p campus-mall ps` 检查 MySQL 和 Redis 就绪。仅绑定回环地址的 13306、16379，数据在项目 docker-data/mysql、docker-data/redis。首次空目录依次执行 schema、seed、002-products、002-products-seed 四份 SQL。已有 M1 数据目录见下方升级步骤。
3. 按下方 PowerShell 命令构建并启动后端。访问 http://127.0.0.1:8080/api/auth/captcha 检查 JSON 与 PNG。普通用户自行注册。首次无管理员时按 `ADMIN_EMAIL`、`ADMIN_PASSWORD` 创建，已有管理员不会随配置变动重置。禁用示例用户仅供筛选。
4. 在 codes/frontend 运行 `npm ci` 和 `npm run dev`，访问 http://localhost:5173/ 或 http://localhost:5173/admin/login 。开发代理转发 /api 和 /uploads 到后端。
5. 联调结束后各端只停止自己的应用，后端在根目录执行 `docker compose -p campus-mall stop` 保留数据。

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

仅测试用 `mvn test`。首次下载依赖需配置可用的 HTTPS Maven 仓库。本机实际命令和 Postman 集合说明见[后端交接](tests/backend/M1.md)。M4 复核空库安装、保留数据重启、构建和测试命令。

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

05 创建购物车、订单和明细表。06 为普通示例用户添加 2025、2026 年已完成的脱敏订单，不扣原有库存，并添加「并发测试耳机」单库存规格。并发验证后取消待付款测试单即可恢复库存。全新数据目录由 MySQL 按挂载编号初始化，该路径待 M4 验证。
