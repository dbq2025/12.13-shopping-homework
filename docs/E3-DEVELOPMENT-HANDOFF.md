# E3 · 智能客服新对话交接指南

**E3.1、E3.2 已审核通过。E3.3 已完成[模型对照](../tests/backend/E3.3.md)与[前端回归](../tests/frontend/E3.3.md)，用户审核通过。本轮真实授权 19 次已用完，未经新授权不得再次调用或提交 Git。** 2026-12-16，规划基线 `abf136b`。按[项目进度](MILESTONES.md)，课程商城 M1–M4、AI 导购 E1/E2 已验收。可查[前端 M4](../tests/frontend/M4.md)、[后端 M4](../tests/backend/M4.md)、[E1.3](../tests/E1/E1.3.md)、[E2](../tests/E2/E2.md)。这些是历史记录，开发时需重新核对环境。后续阶段先给计划，实施和本地提交分别等待用户授权。

## 一、接手顺序

1. 阅读全局协作约定和[项目规则](../AGENTS.md)，再读本指南、[技术设计](E3-AI-SUPPORT.md)、[任务单](tickets/E3-ai-support.md)。
2. 对照 [SPEC](SPEC.md)、[API](API.md)、[MILESTONES](MILESTONES.md)、[E2 导购设计](E2-AI-ASSISTANT.md)。E3.1 和 E3.2 均已写入 API.md。遇到业务冲突先给出证据和影响。
3. 检查 `git status --short`、当前版本、已有修改与双端交接记录。规划时 AGENTS.md 已有修改，另有未跟踪的商城复盘文档，勿覆盖。以接手时状态为准。
4. 仅在用户授权后开展当期开发。后端先按确认流程同步当期契约、交付最小真实接口，前端接入后共同验证。E3.2、E3.3 均须等上一阶段审核通过。无需重复询问已确认的产品选择。

## 二、已确认的 11 项决策

| 编号 | 决策 | 原因 |
|---|---|---|
| Q1 | 公共规则、本人的只读查单、原页面指路 | 有真实业务价值，避免引入新售后交易 |
| Q2 | 重点练检索与评测 | 能定位答错在哪一步并衡量模型价值 |
| Q3 | 用户主导，AI 实现 | 用户练拆任务、审查与独立验收 |
| Q4 | 本地检索，模型只选候选证据 | 回答由已核实的规则支撑 |
| Q5 | 仅咨询主动选中的一笔订单 | 避免猜测最近订单和串单 |
| Q6 | 日常全离线，真实模型仅隔离合成公共题 | 避免私人对话外发 |
| Q7 | 前台导航和用户订单详情共用客服抽屉 | 保留导购入口及原页面操作流程 |
| Q8 | 公共 24 题与订单 10 题，实测无提升也可验收 | 允许模型表现退步，保持评测可信 |
| Q9 | 三阶段逐次审核 | 每次均有能运行、能复查的成果 |
| Q10 | 只记上一有效公共主题，选单每轮重查 | 支持短追问，避免使用过时事实 |
| Q11 | 公开 FAQ 与 USER 查单分接口，不改导购、不增表 | 权限边界清晰，模型实验与日常服务隔离 |

## 三、源码导航

后端路径相对 [com/campus/mall](../codes/backend/src/main/java/com/campus/mall/)，前端路径相对 [src](../codes/frontend/src/)。

| 位置 | 复用点和注意事项 |
|---|---|
| 后端 assistant/AssistantController.java、AssistantService.java、AssistantRules.java | 请求校验、意图与模板组织。客服独立建 support 包 |
| 后端 assistant/AssistantRateLimiter.java、AssistantModelClient.java、AssistantModelParser.java | 独立限流键，参考模型超时和严格校验。导购解析可能发送原文，禁止客服直接调用 |
| 后端 security/SecurityConfig.java、BearerFilter.java、Sessions.java | 公开 POST 要同时考虑放行与跳过令牌校验。默认 authenticated 也允许管理员，查单显式要求 USER |
| 后端 order/OrderController.java、OrderService.java、Orders.java | detail 传非空当前用户 ID 和订单主键。完整详情包含收货信息，严禁原样返回 |
| [订单 SQL](../codes/backend/src/main/resources/mapper/OrderMapper.xml) | 核查按用户过滤；空用户条件可能进入全站查询 |
| 前端 layouts/FrontLayout.vue、components/HeaderCom.vue、components/ShoppingAssistant.vue | 挂载位置、导航和抽屉交互，保留导购显隐规则 |
| 前端 api/assistant.ts、stores/assistant.ts、utils/request.ts | 参考请求取消、快照与旧响应丢弃。匿名 FAQ 与携带 JWT 的查单分别处理 |
| 前端 components/OrderDetail.vue、router/index.ts | 普通和管理端共用详情组件，限定普通用户，沿用原交易确认框 |
| [E2 评测目录](../tests/E2/) | 参考 eval.py、mock.py、browser.cjs 的组织方式，E3 单独记录 |

## 四、工作区与交付

- 同一对话负责两端时按职责分开操作。前端只写 codes/frontend/、tests/frontend/。后端写 codes/backend/、tests/backend/，统一维护公共文档、任务与进度。接口或权限变化按项目约定说明影响并确认，仅后端更新 API.md。E3 无数据库迁移计划。
- 共享 main，不切分支、不清理还原、不改写历史、不删锁。默认只读 Git，不暂存、提交或推送。保留原有修改及 M1–M4、E1/E2 记录。答题纸只读，不代写报告。WorkBuddy 只读。
- 优先使用项目目录和非 C 盘，构建前核对缓存、临时目录和输出，主动写 C 盘须明确授权。仅后端可在根目录用 `docker compose -p campus-mall` 管理本项目 MySQL、Redis，遵守项目禁止项。隔离测试，不干扰现有服务。
- 前后端分别写 tests/frontend/E3.n.md 和 tests/backend/E3.n.md，n 取当期编号。真实接口就绪立即接入，验收关闭 Mock，失败不退回模拟。禁止输出凭据、个人信息或真实对话。真实模型须另行授权。

每阶段按以下顺序汇报，随后暂停等待审核。

1. 已实现范围、改动文件、接口和服务状态。
2. 实际测试步骤、通过数、失败项、证据路径与未验证项。
3. 一个关键取舍、值得用户阅读的具体源码位置和易错点。
4. 用户独立验收操作、预期现象、遗留问题和下一阶段解锁条件。

## 五、历史启动提示词（仅 E3.1，已执行，不作为后续授权）

复制以下内容到同一项目的新 Codex 对话。

```text
你现在负责校园数码商城 E3 智能客服模块的代码开发。

这个模块是我个人额外增加的 AI 编程学习项目。此前已经通过 grill-me 完成需求讨论和技术方案确认。

请先阅读以下文件：
- AGENTS.md
- docs/E3-DEVELOPMENT-HANDOFF.md
- docs/E3-AI-SUPPORT.md
- docs/tickets/E3-ai-support.md
- docs/SPEC.md
- docs/API.md
- docs/MILESTONES.md
- docs/E2-AI-ASSISTANT.md

然后检查 Git 工作区及现有相关源码。

按照已经确认的规划，开始实施 E3.1 离线知识客服，负责该阶段前后端开发、真实联调和测试验收。

不要擅自扩大功能范围，不要破坏已验收的商城和导购功能。遇到确实影响方案的分歧，先向我说明。

我负责需求决策、代码审查和独立验收，你负责具体实现。在重要技术决策处，结合实际源码向我解释原理、选择理由和可能的坑。

每完成一个阶段，汇报实现内容、实际测试证据、遗留问题、值得我学习的核心代码，以及我需要亲自完成的验收任务，然后暂停等待我审核。

本次只授权实施 E3.1，不提前开发 E3.2 和 E3.3，不提交或推送 Git，不调用真实外部模型。
```
