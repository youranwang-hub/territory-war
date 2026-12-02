# TCP 联机基础版技术设计

当前协议为 TERRITORY/7；生命周期与再战状态详见 MATCH-LOOP.md、RESULT-POLISH.md。以下保留基础分层设计，分析/重连规则另见 ANALYSIS-DELIVERY.md。

采用 Java 17 Socket、DataInputStream/DataOutputStream，UTF 加二进制状态，不执行 Java 原生对象反序列化。当前握手 TERRITORY/7，随后发送 CREATE、JOIN 房间号、MATCH 或 RESUME 房间号，再发送令牌。成功返回 OK、房间号、席位。对局命令为 READY、MOVE 方向、PING、LOADOUT 两技能、CAST 槽位、LEAVE，不接受客户端坐标、归属、能源或比分。短连接账号/战报协议见 ACCOUNTS.md。

每个 Room 拥有独立 GameEngine。全局单线程定时器以 20Hz 遍历房间，房间状态为 WAITING、COUNTDOWN、RUNNING、FINISHED。双方准备后开始三秒倒计时。房间锁保护准备、方向与模拟，服务端单调时钟提供时间增量。结束状态保持 30 秒后释放房间；房间最多存活 10 分钟。最多 64 条连接，拒绝额外连接。

网络输入线程仅更新玩家最后一次方向意图，逻辑帧消费意图。服务端每帧广播完整不可变快照，包含固定 60×40 地图、核心、障碍、两名玩家的位置/方向/死亡/保护/轨迹、计时、房间状态及提示。快照约 10KB 加轨迹（双轨迹最坏约 48KB），20Hz，尚未实现增量压缩或插值。

每条连接独立写线程，快照队列容量 1，以新替旧防止阻塞。客户端命令队列 32，两秒心跳，连接超时三秒、读取超时十秒。意外断开后运行中房间进入 RECONNECTING，冻结状态并给予 15 秒；客户端每秒尝试恢复。准备阶段断开解散；主动 LEAVE 按退出处理。

客户端读写均在后台线程；快照通过 SwingUtilities.invokeLater 送入 EDT，界面绘制仅使用快照，不在客户端推进 GameEngine。连接失败可重新连接；窗口关闭释放连接。输入采用 KeyEventDispatcher 的 KEY_PRESSED 物理键码，避免字母按键被输入法文本处理影响；Shift/大小写不改变 WASD 方向，Ctrl/Alt/Meta 快捷键不拦截，连接表单文本框保留文字输入。

同帧圈地和技能仍按蓝橙顺序，账号认证、战绩、Elo 和 15 秒重连已接入，TLS 尚未接入。失焦不暂停；意外断线会暂停。正常关闭服务端将进行中对局作废。其他结算细节见 ANALYSIS-DELIVERY.md。

自动集成测试在随机本机端口启动真实服务端及客户端，验证房间创建/加入、席位、满员和不存在房间拒绝、准备和倒计时、各自输入、完全相同的权威快照、不同房间隔离、断线胜负、快照编码往返。输入回归覆盖 WASD、方向键、小写字符和 Shift，以及松键和 Ctrl 过滤。离屏截图不替代真实输入法和两台电脑的人工试玩。
