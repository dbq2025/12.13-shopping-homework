# E2 · 有证据的商品推荐

2026-12-15 确认，基线 7b21065。[任务单](tickets/E2-ai-assistant.md)。一次交付，交付后等待独立提交授权。

## 用户路径

找两百以内的学习耳机 → 黑色 → 要降噪 → 比较前两款 → 打开详情换规格。展示可撤销条件和匹配依据。无结果时仅建议经查库可行的单项调整，点击才改变条件。需求模糊先询问品类。详情快捷问题随选择更新，支持取消、重试、移动端。会话只在页面内存保留，换身份清空。

## 数据与检索

保留原始种子，24 件虚构演示资料用独立 SQL 补充及回退。校验身份与原描述，先预览，仅在隔离库测试，不覆盖人工编辑，不改库存、订单、价格、表结构。属性按明确语句解析，资料缺失不推断。分类、价格、颜色、型号、功能为硬约束，先筛同一有效在售有货 SKU，再按明确排序或场景、推荐标记、价格及稳定 ID 排序，最多三张卡。比较两个明确目标，重新查库、Java 计算差价。保留列表顺序。换品类重置，追问继承属性和场景，可单独清空。中文金额和常用意图支持离线。

## 模型与安全

POST /api/assistant/chat 增量扩展，兼容旧请求。规则 → 必要时模型解析变化量 → Java 严格校验和合并 → MySQL 检索 → 候选事实 → 可选第二次模型选择有依据的理由 → Java 核实引用并渲染金额、参数和说明。禁用自由生成未经核实的事实。保留 MODEL/LOCAL 意图来源，单列回答来源。失败回退本地规则或模板。HTTPS 与本地模拟限制沿用 E1，无重定向及重试。单次最多 8 秒，两次总预算 12 秒，前端 18 秒。日志仅阶段、类别、耗时和状态，不输出凭据、对话或响应。无新增依赖、表、向量库、流式输出或交易写入。

## 验收

同一隔离库对照 E1 与 E2，40 项覆盖普通搜索 5、预算 4、场景 5、多轮 6、属性 4、比较 4、调整 4、越界 4、模型故障 4。分别记录正确、澄清、降级、证据不足和错误。重点检查商品、价格、库存、条件继承与预算。真实模型独立计数 tmp/e2/model-call-count.json，上限 30 含失败和冒烟，计划 2+20+8。三浏览器、移动视口、前后端构建、限流与原商城交易回归。统一在 tests/E2/E2.md 记录实际证据及限制。

## 从一次真实对话读懂实现

1. 在 [AssistantRules](../codes/backend/src/main/java/com/campus/mall/assistant/AssistantRules.java) 看“黑色的呢”。先提取本轮增量，再由 Query.merged 继承预算、用途和功能。用户取消某个标签时走本地 clear，避免模型误删其他限制。首次只给预算时，下一轮补品类要继承该预算。
2. 在 [AssistantModelParser](../codes/backend/src/main/java/com/campus/mall/assistant/AssistantModelParser.java) 对照 [意图提示词](../codes/backend/src/main/resources/prompts/assistant-system.txt)。提示词描述输出，服务端独立检查完整字段、类型、枚举、引用范围与用户明示条件。模型可补足“两张百元钞”等隐含条件。比较目标的序号、S 编号、选卡引用都在本地解析，模型无权生成数据库主键。
3. 在 [检索 SQL](../codes/backend/src/main/resources/mapper/AssistantMapper.xml) 看同一行过滤及 ROW_NUMBER。若商品只有白色 110 元、黑色 150 元，查询 120 元以内黑色不能组合出一个不存在的低价黑色 SKU。先挑一个符合条件的规格，再用 [ProductFacts](../codes/backend/src/main/java/com/campus/mall/assistant/ProductFacts.java) 筛产品级证据并排序。当前目录小，Java 对全部匹配商品计算后取三款。放大商品量之前要测扫描成本和内存占用。
4. 在 [AssistantService](../codes/backend/src/main/java/com/campus/mall/assistant/AssistantService.java) 看参考序号和当前详情的分工。比较或单品问价不会重写上一组推荐。对比表按用户选择的顺序渲染，差额取两个 BigDecimal 相减的绝对值。资料缺失只能写未提供。
5. 在 [AssistantModelClient](../codes/backend/src/main/java/com/campus/mall/assistant/AssistantModelClient.java) 看第二次调用。候选列表为 P1、P2、P3，每款只传受限事实短句。模型只返回类似 `{"ref":"P1","fact":2}` 的选择，序号从 1 开始。服务端检查候选、证据位置和用途，再用原商品信息组织文案。比自由生成更易验证，但措辞变化有限，证据相关性仍要人工抽查。候选中无适配用途时保留明确提示。
6. 在 [前端会话](../codes/frontend/src/stores/assistant.ts) 看 AbortController、请求快照及代次检查。停止用于结束等待，重试仍沿用原问题与 SKU。客户端断开不能证明供应商尚未收到请求。

## 实验结论与边界

[真实验收记录](../tests/E2/E2.md) 将 E1 原库、补资料后的同一版本、E2 分开。每个指标只对对应的样本和断言负责。课程种子含并发测试商品，如其仍在售、有货，宽泛检索可能命中。资料按商品共享，无法表达同款不同规格的续航差异。规则支持常用中文金额和固定场景，复杂口语可能需要澄清。方案没有引入销量权重、自由生成、向量数据库、流式输出或代客下单。
