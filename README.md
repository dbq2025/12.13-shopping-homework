# 校园数码商城

一套单商户数码商城，覆盖购物前台与管理后台。当前仅完成开发前规划，尚无可运行应用。

## 开发入口

1. 阅读 [协作规则](AGENTS.md)、[技术规格](docs/SPEC.md) 和 [接口契约](docs/API.md)。
2. 从 [里程碑](docs/MILESTONES.md) 进入 M1，前后端可并行开发。按 [开源来源](docs/REFERENCES.md) 核实复用范围。
3. 通过浏览器和 Postman 验证同一笔订单的购买、发货、收货和统计。课程答题纸保留在本地，由本人完成。

## 计划中的本机启动顺序

以下命令待 M1 建立工程后验证。环境为 JDK 17、Maven、Node.js、npm 和 Docker Desktop。先核对缓存与 Docker 存储，避免未经授权写入 C 盘。

1. 根目录从 .env.example 配置本机 .env，填入数据库、Redis、JWT 所需值。使用本机环境变量或 IDE 为 Java 加载同一配置。禁止提交真实凭据。
2. 根目录运行 `docker compose up -d`，用 `docker compose ps` 检查 MySQL 和 Redis 就绪。首次空库使用 database/schema.sql 和 database/seed.sql，已有数据不覆盖。
3. 在 codes/backend 运行 `mvn spring-boot:run`，接口端口 8080。
4. 在 codes/frontend 运行 `npm ci` 和 `npm run dev`，访问 http://localhost:5173/ 或 http://localhost:5173/admin/login 。开发代理转发 /api 和 /uploads 到后端。
5. 结束时停止应用，根目录执行 `docker compose stop` 保留数据。

M1 补齐实际版本与启动验证。M4 复核空库安装、保留数据重启、构建和测试命令。
