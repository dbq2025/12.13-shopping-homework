# M1 基础工程与身份认证

**目标**　故事 1–5。用真实账号完成注册、分端登录、修改资料与后台禁用。

**前置依赖**　无，规格和契约已确定

**状态**　done

## 分工

- 前端　Vue 3、Vite、TS 和 npm 锁文件。双布局、登录注册、个人资料、用户管理、Pinia、Axios 和守卫。登录成功先进入资料或后台用户管理。
- 后端　检查 Docker Desktop 存储和端口。建立独立 Compose、环境样例、空库建表及脱敏种子，锁定 Java 17 兼容依赖。实现验证码、BCrypt、JWT、会话、资料、用户管理和通用异常。记录实际启动步骤。
- [接口依赖](../API.md)　M1 全部端点。前端先用 Session、User 形状联调，后端提供普通账号注册路径和本地管理员初始化说明。
- 复用与边界　有来请求封装、认证与分页。排除商品、交易、动态权限和真实邮件。

## 联调顺序（共 9 个接口）

1. 先接 GET /api/auth/captcha，浏览器经 5173 代理请求 8080，确认返回真实图片与 captchaId。此时可提议骨架检查点。
2. 接 POST /api/auth/register、POST /api/auth/login、GET /api/users/me、POST /api/auth/logout，验证会话和退出失效。
3. 接 PUT /api/users/me、POST /api/admin/auth/login、GET /api/admin/users、PATCH /api/admin/users/{id}，验证资料、分页和禁用。

每批后端自测后更新 tests/backend/M1.md，前端接入并更新 tests/frontend/M1.md。遇未就绪接口可先按契约做 UI，已就绪链路尽早实测。

## 验收清单

- [x] 关闭 Mock 后核对 9 个接口，覆盖字符串 ID、带偏移的 expiresAt、分页结构、重复邮箱 40901 和错误验证码 40002。

- [x] 仅本项目 MySQL、Redis 就绪，两端可独立启动并请求真实验证码。
- [x] 注册、重复邮箱、验证码过期、错误密码及正确登录均符合契约。
- [x] 个人资料刷新后保持，退出后旧 Token 失效。
- [x] 管理员可分页检索、编辑、禁用和恢复普通账号，禁用会话失效。
- [x] 游客和普通用户越权分别验证 401 和 403，路由正确拦截。

**验证方式**　浏览器使用两种身份，Postman 复测登录与受限接口，核对用户表无明文密码。

**实际结果**　[后端](../../tests/backend/M1.md) 9 个接口、自测、数据库和 Postman 集合通过。[前端](../../tests/frontend/M1.md) 关闭 Mock，Chrome 真实请求 9/9 通过，含资料刷新、路由和禁用会话。一次 PATCH 502 重试成功，后端经代理复测 3 次成功并补验跨页。2026-12-13 共同验收通过。
