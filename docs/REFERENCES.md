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
