# 校园数码商城协作规则

目标是用最少必要工作完成两门课程并练习 AI 协作。两份本地原始答题纸是业务验收最高依据。先读 docs/SPEC.md、docs/API.md、docs/MILESTONES.md 和当前任务，再检查 git status --short。按 M1–M4 推进，优先复用低耦合实现，记录实际来源、版本、许可和修改，避免扩展范围。每完成一个里程碑（M1-M4），必须执行一次 Git 本地提交。

## 共享工作区

- 前端只写 codes/frontend/ 和 tests/frontend/。后端负责 codes/backend/、database/、compose.yaml、.env.example 和 tests/backend/。
- 两端在各自 tests/<端>/Mn.md 交接。后端统一维护任务、进度与公共说明。接口分歧先记本端记录，按既定契约修实现。确需改约时说明影响，用户确认后仅后端更新 API.md 并交接。
- 每阶段接入已就绪的真实接口。只有两端真实联调并记录证据才可结项。详见 docs/MILESTONES.md。
- 共享 main，不切换分支，不运行 git stash、clean、restore、reset、checkout、pull 或批量清理/还原操作。不覆盖对方改动，不改写历史，不手删 index.lock。
- 默认两端只读 Git。仅后端对话可在用户当次明确授权范围内按指定路径暂存、提交或推送。禁用 git add .、git add -A、git commit -a。先核对暂存区与公开内容。
- 仅后端在仓库根目录运行 Docker Compose，显式指定 -p campus-mall，限本项目 MySQL、Redis。禁止 down -v、prune、rm、删除卷或干扰其他服务。遵守全局 C 盘及文件位置约定，先查缓存、临时目录和 Docker 存储。

## 课程设计答题纸保护

- 前后端答题纸仅供只读分析需求。禁止 AI 编写、填写、修改、覆盖、重新生成答题纸或代写课程设计报告正文。
- 项目完成后由本人独立撰写。AI 可提供源码说明、技术讲解、真实测试记录、接口文档、运行截图及工程设计资料。
- 不得虚构测试结果、开发贡献、成绩或成员信息。答题纸、个人信息和密钥不得提交。
