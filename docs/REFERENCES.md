# 开源参考记录

下表标明选型快照与实际采用范围。M1 采用设计参考，未复制上游源码或素材，也未运行整套上游系统。

| 来源与许可证 | 候选模块 | 迁移边界 | 实际复用 |
|---|---|---|---|
| [LiliShop UI](https://github.com/lilishop/lilishop-ui) · [Apache-2.0](https://github.com/lilishop/lilishop-ui/blob/a84ed343cd099e7e5dea779239ee3e08c323527c/LICENSE) | buyer 的 ShowGoods、Cart、收藏 | 改接单店 SKU 和 Vite，去掉促销和多商家依赖 | 无 |
| [LiliShop](https://github.com/lilishop/lilishop) · [Apache-2.0](https://github.com/lilishop/lilishop/blob/5ac34028078009526ad2580cba7a65faa0fd2644/LICENSE) | CartServiceImpl、OrderServiceImpl | 参考交易规则，不搬入多服务、优惠和缓存链 | M3 后端设计对照，未复制源码，见[交易验证](../tests/backend/M3.md) |
| [Vue3 Element Admin](https://github.com/youlaitech/vue3-element-admin) · [MIT](https://github.com/youlaitech/vue3-element-admin/blob/7c1b0c9945f4a9a128ff2acb2b9e223cae6362f1/LICENSE) | 管理布局、表单表格、分页、请求封装 | 核对路由和状态库版本，去除动态菜单和企业模块 | M1 设计参考，见[前端记录](../tests/frontend/M1.md) |
| [YouLai Boot](https://github.com/youlaitech/youlai-boot) · [Apache-2.0](https://github.com/youlaitech/youlai-boot/blob/b79993cd3f1e5e44fc16d856a9c9dcac37835a1e/LICENSE) | 认证、验证码、JWT、统一异常 | 仅固定角色，检查 JDK 17 和安全框架兼容性 | M1 设计参考，见[后端记录](../tests/backend/M1.md) |

采用前核实目标版本的 LICENSE、NOTICE、文件头和第三方素材权限。若迁移成本过高，记录为设计参考即可。不得引入上游密钥、演示账号数据或来源不明的图片。

实际引入时由对应端在验证记录列出仓库、提交 SHA、上游文件、落地模块、修改及验证结果，随代码保留适用许可、版权、变更及 NOTICE 声明。后端汇总更新本表。

M2 后端通过 Maven 使用 [TwelveMonkeys ImageIO](https://github.com/haraldk/TwelveMonkeys/releases/tag/twelvemonkeys-3.15.0) 的 com.twelvemonkeys.imageio:imageio-webp:3.15.0（父 POM 标注 The BSD License）。ImageStorage 经 ImageIO 解码验证 WebP，未复制或修改上游源码。演示 PNG 为 Java2D 本地绘制。

M4 未新增应用依赖，也未复制第三方源码。回归使用 [Postman Newman](https://github.com/postmanlabs/newman) 6.2.1（Apache-2.0），通过 Node 模块运行项目自编集合，未修改上游。后端截图使用本机已有 playwright-core 1.66.0（Apache-2.0）读取启动日志摘录和公开接口。前端依赖、版本及引用见[前端记录](../tests/frontend/M4.md)。

## E1 · 设计调研

E1.3 复用项目锁定的 Vue、Pinia、Element Plus、Axios 和现有 Playwright Core 验证环境。抽屉、卡片和会话逻辑由本项目实现，未引入外部组件源码或新依赖。2026-12-15 已实际验证下列硅基流动协议，详见 [E1.3 记录](../tests/E1/E1.3.md)。

2026-12-15 核对以下 main 分支文档与许可，版本标记是 README 文件的 Git blob SHA。E1.1 和 E1.2 没有引入 SDK、复制源码或素材，仅参考以下概念。

- [Spring AI](https://github.com/spring-projects/spring-ai#features) · [Apache-2.0](https://github.com/spring-projects/spring-ai/blob/main/LICENSE.txt) · README `62f45035ca77de838861284d342e408334dbb6a3`。参考结构化输出到 Java 类型的思路。当前只有单次意图调用，暂不增加框架适配成本。
- [OpenAI Java SDK](https://github.com/openai/openai-java#retries) · [Apache-2.0](https://github.com/openai/openai-java/blob/main/LICENSE) · README `0c7697a80f5c6d277748d236d3105c67ef61aa6d`。对照超时与默认重试行为，用已有 JDK HttpClient 和 Jackson 控制调用次数，代价是自行维护兼容协议。
- [硅基流动 Chat Completions](https://docs.siliconflow.cn/docs/api/chat-completions-post) · [模型目录](https://www.siliconflow.cn/models)。2026-12-15 参考 v1 接口、JSON 模式和 deepseek-ai/DeepSeek-V4.1-Flash 标识。使用托管 API 协议，未分发模型或第三方实现。E1.2 仅模拟协议，模型参数与账号权限待 E1.3 实测。

## E2 · 导购体验

2026-12-15 延续 E1 的 JDK 17 HttpClient、Jackson、MyBatis、MySQL 8、Vue 3 与 Playwright Core。沿用硅基流动 Chat Completions 的 JSON 模式，真实运行见 [E2 验证](../tests/E2/E2.md)。用户提供的 WorkBuddy 建议用于评估属性资料、排序、对比和评测思路。演示参数为虚构，未复制厂商资料、第三方源码或素材。没有新增项目依赖或许可证。
