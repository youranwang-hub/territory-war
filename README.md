<div align="center">

# Territory War · 领地争夺战

Territory War 是一款用 Java 开发的双人实时圈地游戏。离开领地后，飞行器会留下轨迹。安全返回就能圈地，对手也可以趁你返回前截断轨迹。

赛前可选择技能和预览随机地图，赛后可回顾双方的路线与领地变化。

<img height="24" alt="Java 17" src="https://img.shields.io/badge/Java-17-5956AC?style=flat&amp;labelColor=2D3148"> <img height="24" alt="UI Swing / Graphics2D" src="https://img.shields.io/badge/UI-Swing%20%2F%20Graphics2D-5956AC?style=flat&amp;labelColor=2D3148"> <img height="24" alt="Network TCP" src="https://img.shields.io/badge/Network-TCP-396E62?style=flat&amp;labelColor=2D3148"> <img height="24" alt="Storage SQLite" src="https://img.shields.io/badge/Storage-SQLite-396E62?style=flat&amp;labelColor=2D3148">

[预览](#游戏展示) · [玩法](#核心玩法) · [架构](#技术架构与实现) · [运行](#快速启动) · [目录](#项目目录) · [测试](#测试与验证) · [开发手记](#开发手记)

![随机地图中的双人对战：领地、暴露轨迹与技能栏](docs/assets/battle.png)

</div>

## 游戏展示

| 技能装配与地图预览 | 对局分析 |
| :---: | :---: |
| ![备战页：Q/E技能选择与服务端确认的地图](docs/assets/preparation.png) | ![复盘页：双方领地占比随时间变化](docs/assets/analysis.png) |

<details>
<summary>查看商城与外观预览</summary>

![商城：外观收藏、装备状态与动态战场预览](docs/assets/shop.png)

</details>

[观看或下载演示视频（MP4）](Java大作业演示视频.mp4)

截图取自项目已有课程报告中的客户端画面，使用隔离测试账号；战绩与成长数据由引擎模拟生成，演示对局采用加速逻辑时间。

## 技术实现

客户端使用 Java 17、Swing 和 Graphics2D 绘制对局画面，通过 TCP Socket 与服务端通信。服务端统一判定碰撞、领地归属和对局结果，让双方看到一致的游戏状态。战绩等数据保存在 SQLite 中。

## 核心玩法

在 60 × 40 的网格中，两名玩家操控持续移动的飞行器。离开己方领地后会留下暴露轨迹，返回领地后才完成圈地。路线越长，可能获得的面积越大，也越容易被对手截断。死亡会损失部分领地，并回到出生点重新出发。

- **短局对抗**：单局最长 180 秒，达到 70% 领地占比可提前获胜；支持竞技匹配和六位房号好友局，不含 AI 对手。
- **技能与资源取舍**：局前盲选两种技能，护盾、减速、撤离和超载分别对应不同风险；局内结合能源节点、补给和默认加速选择进攻时机。
- **可复现的随机战场**：除固定地图外，支持按种子生成左右镜像地图，备战时预览双方实际使用的布局。
- **局后回顾与再战**：查看领地趋势、移动热力图和关键事件；好友双方确认后留在原房间重新选技，竞技再战则重新匹配。
- **成长与外观分离**：Elo、段位、成就记录对战成果；疆域币和经验用于成长展示与外观收藏，等级和装备不增加战斗属性。
- **战报与音频**：支持 DOCX / PDF 战报、XLSX 战绩导出及只读预览，音乐和音效由代码合成并独立控制音量。

详细技能规则见 [战术设计](docs/TACTICS.md)，可调参数见 [技能配置](src/main/resources/tactics.properties) 和 [奖励配置](src/main/resources/rewards.properties)。

## 技术架构与实现

```mermaid
flowchart LR
    A["Swing 客户端 A"] -->|操作意图 / TCP| S["GameServer：房间与生命周期"]
    B["Swing 客户端 B"] -->|操作意图 / TCP| S
    S --> G["GameEngine：移动、碰撞、圈地与胜负"]
    G -->|不可变快照，经服务端发送| A
    G -->|不可变快照，经服务端发送| B
    G -->|观察者回调| C["BattleCollector：采样与事件"]
    S -->|异步结算| R["AccountRepository / SQLite"]
    C -->|分析数据随结算保存| R
```

### 规则统一在服务端计算

客户端只发送转向、施法、准备等操作意图，位置、碰撞、领地与胜负由服务端 `GameEngine` 计算。`GameMap` 分别用二维数组保存归属、核心区和障碍，让渲染、通行与圈地共享同一地图模型；核心规则不依赖 Swing、Socket 或 JDBC，也能单独测试。

服务端以 20Hz 调度并发送全量 `Snapshot`。协议使用 `DataInputStream` / `DataOutputStream` 显式读写字段；每条连接的快照队列只保留最新一份，避免慢客户端拖住模拟。全量同步便于建立和恢复状态，但带宽开销高于增量协议。客户端在后台读写网络，通过 EDT 更新 Swing，短时位置插值只影响显示，不改变碰撞结果。

代码入口：[GameEngine](src/main/java/territory/core/GameEngine.java)、[GameMap](src/main/java/territory/core/GameMap.java)、[GameServer](src/main/java/territory/net/GameServer.java)、[Snapshot](src/main/java/territory/net/Snapshot.java)。

### 双 BFS：只填充本次新围住的区域

仅将“从地图边界不可达”的格子判为圈地，会把原来就封闭的空洞一起填入。`TerritoryManager` 在加入本次轨迹前后分别执行外部 BFS，取两次可达集合的差，再合并轨迹、过滤障碍与敌方核心。所有变化先计算完成，再统一提交，避免扫描过程中修改地图影响判断。

四邻接网格中，两次遍历与候选扫描的总时间、辅助空间均为 **O(宽 × 高)**。死亡后的领地腐蚀也使用多源 BFS，从边缘向内删除并保留核心。

代码入口：[TerritoryManager](src/main/java/territory/core/TerritoryManager.java)。

### 随机地图：生成之后还要验证

`MapGenerator` 按种子生成镜像障碍和能源节点，`MapValidator` 检查出生安全区、对称性、全图连通性、局部通行度及自动转向的小循环。尝试次数有上限，失败时回退固定布局，避免无限重抽。

对局保存完整初始 `MapDefinition`，而不只保存种子。即使后续调整生成算法，历史战报仍能展示原来的地图。

代码入口：[MapGenerator](src/main/java/territory/core/MapGenerator.java)、[MapValidator](src/main/java/territory/core/MapValidator.java)。

### 房间可以延续，单局状态必须隔离

每场对局有独立 UUID。客户端指令携带当前对局标识，好友再战时重建引擎、采集器和输入状态，旧局延迟到达的操作不会作用于新局。再战还需等待结算保存完成及双方确认。

进行中意外断线会冻结模拟，允许玩家在 **15 秒**内使用原账号令牌恢复席位。主动退出按退出规则结算；服务端重启后，内存房间无法恢复。

设计说明：[网络通信](docs/NETWORK.md)、[对局生命周期](docs/MATCH-LOOP.md)。

### 事务负责完整写入，唯一标识负责防止重复

账号与战绩通过 `AccountRepository` 访问 SQLite。一次结算在同一事务中保存双方成绩、积分、奖励、地图与分析数据，任一步写入失败则整体回滚；对局 UUID 防止重试时重复计分。

商城价格由服务端目录提供，购买事务同时处理余额、所有权与请求收据，重复请求不重复扣款。结算放在独立执行器中，避免磁盘 I/O 阻塞游戏调度。密码使用随机盐和 PBKDF2-HMAC-SHA256 保存，客户端通过会话令牌访问账号数据。

代码入口：[SqliteAccountRepository](src/main/java/territory/account/SqliteAccountRepository.java)。

### Swing 自绘与战绩分析

界面使用 Graphics2D 绘制地图、飞行器、轨迹和反馈效果。战场、比分和技能栏分区布局，地图按等比缩放；圈地高亮由确认后的归属差分触发，重生时重置插值基线，避免飞行器在画面上横穿地图。

`GameObserver` 将规则事件交给 `BattleCollector`，采集领地趋势、移动到访次数及关键事件。分析页将这些数据绘制成曲线、热力图和事件线，并支持战报导出。它用于回顾对局，不是逐帧操作回放。

代码入口：[BattlePolish](src/main/java/territory/client/BattlePolish.java)、[BattleCollector](src/main/java/territory/analysis/BattleCollector.java)、[AnalysisPanel](src/main/java/territory/client/AnalysisPanel.java)。

## 快速启动

### 环境

- Windows、PowerShell、**JDK 17 或以上**，配置 `JAVA_HOME` 或确保 PATH 中可找到 JDK。
- 首次运行需联网下载依赖，脚本会校验固定 SHA-256；依赖准备完成后可离线运行。
- 使用项目自带 PowerShell 脚本编译，无需 Maven / Gradle。PDF 导出需要中文 TrueType 字体，默认使用 Windows 黑体，配置见 [文件与音频说明](docs/ANALYSIS-DELIVERY.md)。

```powershell
git clone https://github.com/youranwang-hub/territory-war.git
cd territory-war
./scripts/setup.ps1
./scripts/run.ps1 -Mode server
```

保持服务端运行，再打开两个 PowerShell 窗口，分别在项目根目录执行：

```powershell
./scripts/run.ps1 -Mode client
```

脚本会编译源码并复制配置。若未找到 JDK，可在启动或测试命令后添加 `-JdkHome '你的JDK目录'`。

### 连接并开始一局

1. 同机连接使用 `127.0.0.1:5050`；局域网填写服务端电脑 IP，并允许 Java 通过专用网络防火墙。客户端与服务端需使用匹配版本。
2. 两名玩家注册、登录不同账号。在大厅选择竞技匹配，或由一方创建好友房，另一方输入六位房号加入。
3. 备战时选择 Q / E 两种不同技能。好友房主可在双方未准备时配置地图，点击应用后同步预览。
4. 双方锁定技能，倒计时后开始。结算时可查看战报，或选择再次对战。

| 联机操作 | 按键 |
| --- | --- |
| 转向（飞行器持续移动） | WASD 或方向键 |
| 两槽技能 | Q / E，也可点击技能卡 |
| 默认免费加速 | 长按空格 |

联机失焦不暂停；关闭窗口属于主动退出。意外断线时客户端自动尝试重连。

<details>
<summary>本地双人模式与自定义服务端</summary>

无需账号体验本地共用键盘对战：

```powershell
./scripts/run.ps1 -Mode local
```

蓝方使用 WASD、Q/E、空格；橙方使用方向键、U/O、Shift。Enter 开始或暂停，Esc 返回暂停/菜单，暂停时 R 重开。本地模式不记录账号战绩。

自定义端口和数据库位置：

```powershell
./scripts/run.ps1 -Mode server -Port 5051 -Database 'D:/game-data/territory-war.db'
```

客户端连接时填写相同端口。默认数据位于 `data/territory-war.db`；手工备份前应停止服务端。

</details>

## 项目目录

```text
src/main/java/territory/
  core/        网格规则、圈地、碰撞、技能与地图生成
  net/         TCP 连接、房间生命周期与状态快照
  account/     认证、SQLite 仓储、积分、成长与外观交易
  analysis/    对局采样、图表、战报编码与文件读写
  client/      Swing 场景、输入、渲染与音频
src/main/resources/  技能与奖励配置
src/test/java/       自动化测试与视觉检查入口
scripts/             依赖准备、构建、启动与测试
docs/                技术设计与界面设计记录
  assets/            README 展示截图
```

运行后生成的 `lib/`、`build/` 和 `data/` 分别存放依赖、编译输出及本地数据。

## 测试与验证

```powershell
./scripts/test.ps1
```

测试采用可直接运行的 Java 检查入口，使用隔离数据库和本机随机 TCP 端口。下表说明代码覆盖的场景，不作为所有环境下的通过率或性能承诺。

| 关注点 | 测试场景与入口 |
| --- | --- |
| 圈地与碰撞 | 合法闭合、旧空洞、核心保护、非法路径和重生：`CoreTest`、`EngineTest` |
| 随机地图 | 1000 个种子的校验、确定性、编解码与强制回退：`MapGenerationTest` |
| 技能与输入 | 冷却、施法失败、长按加速、WASD、失焦清键：`TacticsTest`、`BoostTest`、`InputTest`、`HoldInputTest` |
| 持久化与交易 | 重复结算、并发扣款、故障回滚、迁移与装备保存：`RepositoryTest`、`EconomyTest`、`ShopTest` |
| 真实 TCP 与生命周期 | 房间隔离、联机购买、连续 10 局好友再战、旧命令及重连超时：`NetworkTest`、`ShopNetworkTest`、`MatchLoopTest`、`ReconnectTest` |
| 文件与界面 | 战报读写、采样授权、音频数据、效果清理及离屏布局：`AnalysisTest`、`PolishTest`、`RenderTest` |

完整执行清单见 [test.ps1](scripts/test.ps1)，测试源码见 [src/test/java](src/test/java)。多尺寸原生窗口检查另有 `PreparationVisualTest`、`ShopVisualTest` 等入口，位于 [客户端测试目录](src/test/java/territory/client)。自动化检查之外，跨机器长时间对战、网络抖动、高 DPI 与实际音频听感仍需补充人工验证。

## 开发手记

**同一份状态需要有明确的维护者。** 如果客户端也计算胜负、修改领地，双方就需要处理更多冲突。本项目把竞技判定集中在服务端，让客户端负责交互与表现。代价是客户端需要等待确认，并用插值改善显示连续性。

**再战是一次状态重建。** 保留好友房号不等于保留上一局引擎。新的 UUID、输入队列、采集器和准备状态需要一起更新，否则延迟消息和旧统计会进入下一局。

**界面反馈与规则结果分开。** 填色扩散、粒子和结算动画按表现时间播放，领地归属和胜负在服务端已经确定。这样可以调整动画，而不改变碰撞或结算时机。

## 已知限制与相关文档

- 当前联机面向本机或可信局域网，传输未启用 TLS，也未实现 NAT 穿透。
- 竞技匹配按可用房间配对，尚未按 Elo 分段；同一逻辑片段内双方闭合仍按固定蓝橙顺序处理，极端情况下存在顺序偏差。
- 全量快照尚未增量压缩，未测定大规模并发容量。绘制定时器频率也不代表稳定显示帧率。
- 重连仅恢复进行中的内存对局，无法跨服务端重启；持续磁盘故障可能保存失败，尚无可靠补偿日志。
- 复盘是采样分析，不提供逐帧回放；文件预览不支持旧 DOC/XLS 或通用公式重算。

| 文档 | 内容 |
| --- | --- |
| [核心技术设计](docs/TDD-V1.0.md) | 网格、双 BFS、随机地图、成长及交易设计 |
| [网络设计](docs/NETWORK.md) / [对局生命周期](docs/MATCH-LOOP.md) | 同步、线程、房间状态与再战隔离 |
| [账号与持久化](docs/ACCOUNTS.md) | 认证、战绩和事务设计 |
| [战术规则](docs/TACTICS.md) | 技能、能源与碰撞规则 |
| [分析、文件与音频](docs/ANALYSIS-DELIVERY.md) | 采样、导出、读取及音频实现 |
| [对战反馈](docs/GAME-FEEL.md) / [结算交互](docs/RESULT-POLISH.md) | 动画、反馈与局后操作 |

部分文档保留了早期设计与迭代记录，其中旧协议、参数和功能范围需结合后续章节及当前源码阅读。

## 项目背景

本项目最初为 Java 面向对象程序设计课程开发。
