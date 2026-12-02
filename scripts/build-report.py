"""Build a reviewable course report by patching the supplied template package.
Run with the bundled document Python. Original parts remain byte-for-byte intact.
"""
from pathlib import Path
from copy import deepcopy
from hashlib import sha256
from zipfile import ZipFile, ZIP_DEFLATED
from lxml import etree as E
from PIL import Image, ImageDraw, ImageFont
import json

ROOT = Path(__file__).resolve().parent.parent
TMP = ROOT / 'build/report'
OUT = ROOT / 'output/report'
TMP.mkdir(parents=True, exist_ok=True)
OUT.mkdir(parents=True, exist_ok=True)
SOURCE = ROOT / '课程项目报告模版.docx'
W = 'http://schemas.openxmlformats.org/wordprocessingml/2006/main'
R = 'http://schemas.openxmlformats.org/officeDocument/2006/relationships'
NS = {'w': W}
q = lambda name: '{'+W+'}'+name
original = ZipFile(SOURCE)
parts = {name: original.read(name) for name in original.namelist()}
tree = E.fromstring(parts['word/document.xml'])
body = tree.find(q('body'))
source = [deepcopy(x) for x in body]

contract = f'''# Template execution contract
Reference: {SOURCE}
SHA-256: {sha256(SOURCE.read_bytes()).hexdigest()}
Reference render: build/report/template-reference/template.pdf and page-1..5.png.
Renderer fallback: packaged render_docx.py diagnosed missing LibreOffice; native Word
read-only PDF export plus Poppler used instead. All five reference pages inspected.
Page geometry: 11900 x 16840 twips, top 1420, left/right 560, bottom 280.
Three source sections retained, including their original header and footer distances.
Title role: source body child 15, Title/a4, centered, source run formatting retained.
Heading roles: body child 25 (Heading 1/1), child 26 (Heading 2/2).
Body role: source child 28, 10.5 pt source run, left indent 1240 twips.
Cover: source children 0..24, school logo and header line retained. Only title and
right column of metadata table 22 are editable. Unknown identity becomes 待填写.
Body slots: children 25..75 are explanatory/example slots, replaced with project
content using cloned heading/body roles, cloned section break 53 and final sectPr.
Example image2.png and all opaque source package parts remain preserved even when
the example drawing is no longer used. Existing relationships stay unchanged.
Tables: comparable technical/test records only, 9700 twips, light gray borders,
source black typography with pale header fill; repeated headers, expanding rows.
Figures: new source-derived inline drawings; actual app screenshots explicitly
identified as automated examples. New relationship IDs and new PNG parts only.
Page breaks: allowed before new logical content pages; no page geometry changes.
All original parts except document.xml and document.xml.rels are preserve-only.
No TOC/PAGE fields are introduced; source field/numbering/header parts retained.
Identity, personal contribution and manual two-human test experience are not invented.
'''
(TMP / 'artifact.md').write_text(contract, encoding='utf-8')
(TMP / 'template-parts.json').write_text(json.dumps({n: {'bytes': len(v), 'sha256': sha256(v).hexdigest()} for n,v in parts.items()}, indent=2), encoding='utf-8')

def text(node, value):
    props = deepcopy(node.find(q('pPr')))
    first = node.find(q('r'))
    runprops = deepcopy(first.find(q('rPr'))) if first is not None else None
    for child in list(node): node.remove(child)
    if props is not None: node.append(props)
    run = E.SubElement(node, q('r'))
    if runprops is not None: run.append(runprops)
    t = E.SubElement(run, q('t')); t.set('{http://www.w3.org/XML/1998/namespace}space','preserve'); t.text=value
    return node

def p(value, kind='body', page=False):
    template = source[25 if kind=='h1' else 26 if kind=='h2' else 28]
    node = text(deepcopy(template), value)
    props = node.find(q('pPr'))
    if props is None: props = E.SubElement(node,q('pPr')); node.insert(0,props)
    if page: E.SubElement(props,q('pageBreakBefore'))
    if kind=='body':
        spacing=props.find(q('spacing'))
        if spacing is None: spacing=E.SubElement(props,q('spacing'))
        spacing.set(q('after'),'100'); spacing.set(q('line'),'280');spacing.set(q('lineRule'),'auto')
    body.append(node);return node

def table(headers, rows, widths):
    t=E.SubElement(body,q('tbl'));pr=E.SubElement(t,q('tblPr'));E.SubElement(pr,q('tblW'),{q('w'):str(sum(widths)),q('type'):'dxa'})
    borders=E.SubElement(pr,q('tblBorders'))
    for edge in ['top','left','bottom','right','insideH','insideV']:E.SubElement(borders,q(edge),{q('val'):'single',q('sz'):'4',q('color'):'D9D9D9'})
    margins=E.SubElement(pr,q('tblCellMar'))
    for edge in ['top','left','bottom','right']:E.SubElement(margins,q(edge),{q('w'):'90',q('type'):'dxa'})
    grid=E.SubElement(t,q('tblGrid'))
    for width in widths:E.SubElement(grid,q('gridCol'),{q('w'):str(width)})
    for ri,row in enumerate([headers]+rows):
        tr=E.SubElement(t,q('tr'))
        if ri==0:E.SubElement(E.SubElement(tr,q('trPr')),q('tblHeader'))
        for ci,value in enumerate(row):
            tc=E.SubElement(tr,q('tc'));tcpr=E.SubElement(tc,q('tcPr'));E.SubElement(tcpr,q('tcW'),{q('w'):str(widths[ci]),q('type'):'dxa'})
            if ri==0:E.SubElement(tcpr,q('shd'),{q('fill'):'E6EEF8'})
            cp=E.SubElement(tc,q('p'));r=E.SubElement(cp,q('r'));rp=E.SubElement(r,q('rPr'));E.SubElement(rp,q('rFonts'),{q('eastAsia'):'宋体'});E.SubElement(rp,q('sz'),{q('val'):'21'})
            if ri==0:E.SubElement(rp,q('b'))
            E.SubElement(r,q('t')).text=str(value)

rels=E.fromstring(parts['word/_rels/document.xml.rels'])
new_parts={}
def figure(path, caption, width=6.4):
    index=len(new_parts)+1;rid='reportFigure'+str(index);name='report-'+str(index)+'.png';image=Image.open(path);cx=int(width*914400);cy=int(cx*image.height/image.width)
    new_parts['word/media/'+name]=Path(path).read_bytes()
    E.SubElement(rels,'{http://schemas.openxmlformats.org/package/2006/relationships}Relationship',Id=rid,Type=R+'/image',Target='media/'+name)
    drawing=E.fromstring(f'''<w:p xmlns:w="{W}" xmlns:r="{R}" xmlns:wp="http://schemas.openxmlformats.org/drawingml/2006/wordprocessingDrawing" xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:pic="http://schemas.openxmlformats.org/drawingml/2006/picture"><w:pPr><w:jc w:val="center"/></w:pPr><w:r><w:drawing><wp:inline><wp:extent cx="{cx}" cy="{cy}"/><wp:docPr id="{100+index}" name="{name}"/><a:graphic><a:graphicData uri="http://schemas.openxmlformats.org/drawingml/2006/picture"><pic:pic><pic:nvPicPr><pic:cNvPr id="{index}" name="{name}"/><pic:cNvPicPr/></pic:nvPicPr><pic:blipFill><a:blip r:embed="{rid}"/><a:stretch><a:fillRect/></a:stretch></pic:blipFill><pic:spPr><a:xfrm><a:off x="0" y="0"/><a:ext cx="{cx}" cy="{cy}"/></a:xfrm><a:prstGeom prst="rect"><a:avLst/></a:prstGeom></pic:spPr></pic:pic></a:graphicData></a:graphic></wp:inline></w:drawing></w:r></w:p>''')
    body.append(drawing);p(caption)

# A small source-native engineering diagram, not illustrative game art.
im=Image.new('RGB',(1400,420),'white');draw=ImageDraw.Draw(im);font=ImageFont.truetype('C:/Windows/Fonts/simhei.ttf',30)
boxes=[(35,45,390,165,'Swing 客户端','输入与快照绘制'),(520,45,880,165,'TCP 服务端','房间与权威模拟'),(1010,45,1370,165,'SQLite 仓储','账号与事务结算'),(520,260,880,385,'观察者与分析','采样 热力图 事件')]
for x1,y1,x2,y2,a,b in boxes:
    draw.rounded_rectangle((x1,y1,x2,y2),14,outline='#99a7b6',width=3);draw.text((x1+28,y1+22),a,font=font,fill='black');draw.text((x1+28,y1+65),b,font=font,fill='black')
for a,b in [((390,105),(520,105)),((880,105),(1010,105)),((700,165),(700,260))]:
    draw.line((a,b),fill='#476b92',width=4);x,y=b
    draw.polygon([(x,y),(x-12,y-8),(x-12,y+8)] if a[1]==b[1] else [(x,y),(x-8,y-12),(x+8,y-12)],fill='#476b92')
im.save(TMP/'architecture.png')

for child in list(body):body.remove(child)
for child in source[:25]:body.append(deepcopy(child))
text(body[15],'领地争夺战课程项目报告')
for i,row in enumerate(body[22].findall(q('tr'))):
    cells=row.findall(q('tc'))
    if len(cells)>1:text(cells[1].find(q('p')),'领地争夺战 Territory War' if i==0 else '待填写')

p('一 项目概述','h1')
p('1.1 项目简介','h2')
p('本项目使用 Java 17 实现双人实时领地竞技游戏。两名真人分别通过客户端连接同一服务端，操控箭头角色闭合轨迹扩张领地，并利用能源节点和主动技能争夺优势。标准地图为 60×40 格，基础速度每秒 6 格，对局 180 秒，达到 70% 可通行格占比可提前获胜。')
p('本文依据当前代码、实际自动化测试和渲染结果整理。姓名、学号及个人贡献尚待作者填写；截图与演示采用注明的自动化示例，不代表未经执行的双人手工测试或性能测量。')
p('1.2 主要功能概述','h2')
figure(TMP/'architecture.png','图 1 系统模块及主要数据流')
p('联机流程覆盖注册登录、好友房间、竞技快速匹配、技能盲选、准备倒计时、服务器状态同步、胜负结算与断线重连。局内具有圈地、侵占、轨迹切断、边缘腐蚀、能源节点、随机补给和五种主动技能。局外提供 Elo 排行、历史战绩、成就称号、战报分析、文件读写与可控音频。')
p('1.3 创新点','h2')
p('领地控制与能源收益形成双循环；死亡通过边缘腐蚀改变空间形势；服务端采样提供趋势、热力图和事件线；角色与地图用 Graphics2D 几何绘制，减少美术素材依赖。这些是项目设计特点，不宣称行业首创。')

p('二 系统的设计','h1',True)
p('2.1 相关技术应用','h2')
table(['技术','应用场景','代码位置'],[
['类与封装','地图、玩家、轨迹与技能状态','core'],['接口与多态','观察者、仓储接口和技能枚举策略','GameObserver / AccountRepository'],['数组与集合','二维地图、BFS 队列、轨迹和事件列表','GameMap / TerritoryManager'],['多线程与网络','20Hz 服务端、后台 TCP 读写、EDT 绘制','net / client'],['JDBC 与事务','SQLite 账号、积分、双方战绩与分析','SqliteAccountRepository'],['图形与音频','几何战场、趋势热力图、合成 PCM','BattleCharts / AudioController'],['输入输出流','DOCX/XLSX ZIP XML 与 PDFBox 读写','ReportFiles']],[2000,4000,3700])
p('2.2 系统架构与模块划分','h2')
p('core 保持规则独立，服务器只接收方向和技能槽意图。net 管理房间、协议和快照；account 管理身份、Elo 和事务结算；analysis 收集事件并编码保存；client 在 Swing EDT 更新界面，网络、导出和音频设备操作在后台完成。')
p('2.3 数据结构与数据库设计','h2')
table(['表','主要内容'],[['users','唯一规范用户名、加盐哈希、积分、累计统计与称号'],['matches / participants','唯一比赛 ID、结束原因与双方个人结果'],['achievements','用户与成就联合主键，避免重复解锁'],['match_details','双方身份与受限二进制分析数据，参与者才能读取']],[2800,6900])
p('数据库 schema 由版本 1 迁移到 2，只增加分析表；已有账号和战绩不删除。旧版未采样对局明确返回无详细分析，不生成虚假轨迹。')
body.append(deepcopy(source[53]))

p('2.4 关键算法与流程设计','h2',True)
p('圈地使用四邻接多源 BFS。先从地图边界计算闭合前外部可达集合 B，再将本次轨迹加入屏障计算集合 A。本次新增区域为 B−A 与轨迹的并集，过滤障碍和受保护核心后统一修改归属。两次 BFS 防止无关旧空洞被误填，时间和空间复杂度均为 O(宽×高)。')
p('边缘腐蚀先按死亡前面积计算 ceil(N/10)。所有与非己方或越界格相邻的领地同时入队，按 BFS 层次向内遍历；出生核心可被遍历但不删除。可删除格不足目标时安全结束，多块领地各自参与。')
p('不同速度使用每名玩家独立的移动累积器。内部按 1/60 秒片段推进，达到一格才生成候选移动，再统一计算轨迹、角色同格与交换位置碰撞，防止疾行跳过危险格。未轮到移动的玩家不会丢失待执行转向。')
p('服务端每 50ms 驱动引擎并广播状态，目标 20Hz；客户端只绘制权威快照，未进行平滑插值。GameObserver 让采样器接收每秒面积、实际到访位置与关键事件，不在模拟线程进行数据库或文件 I/O。')
p('Elo 使用初始 1200、K=32 的标准期望胜率公式，蓝方变化四舍五入，橙方取相反值。好友房间不改分，作废局不推进累计成长；唯一 UUID 和事务防止重复结算。')
p('运行中意外断线冻结对局并给予 15 秒恢复窗口，凭账号令牌和房间号恢复原席位。主动退出单独发送 LEAVE，不利用重连窗口逃避判负。准备阶段退出解散，正常停服将进行中的比赛作废。')

p('三 详细实现','h1',True)
p('3.1 目录结构及运行说明','h2')
p('源码位于 src/main/java/territory；配置在 src/main/resources；测试位于 src/test。scripts/setup.ps1 固定并校验依赖，run.ps1 编译和启动，test.ps1 执行完整检查，package.ps1 打包源码及依赖，不包含正式数据库。')
p('启动服务端：./scripts/run.ps1 -Mode server。分别启动两个客户端：./scripts/run.ps1 -Mode client。默认地址 127.0.0.1、端口 5050，正式数据库为 data/territory-war.db。升级协议后必须重启服务端和所有客户端。')
p('3.2 核心模块实现','h2')
p('GameEngine.step 对双方候选位置使用同一旧轨迹快照；TerritoryManager 先验证并计算变化，再集中提交。SkillType 为各技能实现不同效果，公共释放校验控制能源和冷却。成功施法才累计次数。')
p('SqliteAccountRepository.saveMatch 在一个事务中写入比赛、双方个人结果、累计统计、积分、成就和分析。遇到第二名玩家写入失败会整体回滚；重试同 UUID 不会重复加分。AccountService 使用随机会话令牌绑定身份，服务端不接受客户端直接提交比分。')
p('ReportFiles.word/excel 通过 ZIP 与 OOXML 生成可编辑文档和数值表格；PDFBox 输出嵌入中文字体的 PDF，并支持文本读取。本地读取仅预览，不修改账号数据库，XML 外部实体被禁用。')
p('3.3 关键问题与解决过程','h2')
table(['问题','原因与处理','验证'],[['WASD 无响应','按物理键码在输入法文本处理前接收方向','大小写、Shift 与松键检查通过'],['异速时转向丢失','快方移动不再重置静止方请求方向','专门回归用例通过'],['补给连续刷新','浮点阈值后减去周期并归零微小负值','相邻帧不重复刷新'],['重复或部分结算','UUID 去重与双方同一数据库事务','重复提交、触发器回滚通过']],[2300,5100,2300])

p('四 测试与结果分析','h1',True)
p('4.1 测试环境与测试策略','h2')
p('验证环境为 Windows 与 JDK 17。核心规则使用无外部测试框架的断言入口；数据库使用临时 SQLite 文件；网络在本机随机端口启动真实服务端和客户端。界面离屏渲染后检查 PNG，导出文件由独立阅读器和 Office/PDF 渲染复核。')
p('4.2 测试用例','h2')
table(['测试组','覆盖范围','实际结果'],[['CoreTest','16 项地图、圈地、腐蚀检查','通过'],['EngineTest','移动、死亡与 12 场种子模拟','通过'],['TacticsTest','50 项技能、节点与补给检查','通过'],['InputTest','物理方向键、快捷键过滤与施法去重','通过'],['RepositoryTest','32 项账号、持久化、Elo 与回滚','通过'],['AnalysisTest','15 项分析、权限、文件读写、PCM','通过'],['NetworkTest','登录、盲选、快照、结算与作废','通过'],['ReconnectTest','真实 15 秒超时、恢复身份与状态','通过'],['RenderTest','本地、联机、账号和分析界面','通过']],[2700,4700,2300])
p('4.3 运行效果与性能评估','h2')
p('所有自动化组均通过。20Hz 是服务端目标调度频率，不等于实测帧率或网络吞吐结论；当前没有广域网延迟、压力容量或长时间音频设备稳定性基准，因此不提供未经测量的性能数字。截图使用明确标注的示例数据。')
p('4.4 已知缺陷和局限性','h2')
p('当前 TCP 未接入 TLS，适用于本机或可信局域网。未实现 NAT 穿透、完整回放、赛季和 AI 对手。同帧圈地仍按固定蓝橙顺序结算，存在顺序偏差。音频实际输出依赖设备，自动化检查只验证 PCM/WAV 数据。旧对局无采样时不能展示详细分析。')
p('4.5 总结与展望','h2')
p('当前版本已将规则、联机、账号和战报串联为可运行流程。后续优先验证两台真实电脑的网络与音频表现，并完善 TLS、同帧公平结算、持久化故障补偿与部署体验；不在课程交付中宣称尚未验证的能力。')

p('五 用户使用手册','h1',True)
p('5.1 登录与进入对局','h2')
p('先运行服务端，再打开两个客户端；两名玩家分别注册不同账号。用户名为 3–20 位字母数字或下划线，密码为 8–128 个字符。输入服务端 IP 和端口后登录；同一账号不能同时占用两个活动房间。')
figure(ROOT/'build/network-form.png','图 2 在线大厅初始界面 实际程序离屏截图')
p('竞技对战时双方点击快速匹配；好友对战由一方创建房间，另一方输入六位房间号加入。选择两个不同技能后点击准备，三秒倒计时结束开始。快速匹配计入 Elo，好友局只记录战绩与成就。')
p('5.2 操作与声音','h2')
p('联机客户端使用 WASD 或方向键转向，Q/E 施放两个技能。本地模式蓝方 WASD 与 Q/E，橙方方向键与 U/O；空格开始或暂停，R 重开。音乐勾选后播放原创合成旋律，音效和音量可独立控制；联机失焦不暂停。')

p('5.3 战报分析与文件读写','h2',True)
p('结束后等待战绩保存成功，或点击刷新资料。在历史战绩选中一场记录，点击查看所选战报，可查看领地趋势、移动热力图和关键事件。对局分析页可导出 Word 与 PDF；历史页可导出 XLSX。')
figure(ROOT/'build/analysis-screen.png','图 3 分析界面 自动化短局示例数据 非实测对战成绩')
p('读取本地 Word/PDF/Excel 会显示只读文本预览，不导入积分或覆盖服务器记录。支持 DOCX、PDF、XLSX；旧二进制 DOC/XLS 不在支持范围。PDF 导出默认使用 Windows 黑体，也可通过 territory.font 指定具有中文字符的 TrueType 字体。')
p('5.4 成就与恢复','h2')
p('个人资料可佩戴已解锁称号，成就页查看条件。意外网络中断时客户端自动尝试恢复原席位，服务端冻结状态最多 15 秒；超时判负。点击断开房间或关闭窗口属于主动退出。')

p('六 参考文献','h1',True)
p('本项目代码与设计文档：README.md、docs/TDD-V1.0.md、NETWORK.md、TACTICS.md、ACCOUNTS.md、ANALYSIS-DELIVERY.md。')
p('Oracle Java 17 API 文档 https://docs.oracle.com/en/java/javase/17/docs/api/ ，用于 Swing、Socket、Java Sound 与 JDBC 接口。')
p('SQLite JDBC 官方项目 https://github.com/xerial/sqlite-jdbc ，Apache PDFBox 官方文档 https://pdfbox.apache.org/ ，用于数据库驱动与 PDF 读写。')
p('OWASP Password Storage Cheat Sheet https://cheatsheetseries.owasp.org/cheatsheets/Password_Storage_Cheat_Sheet.html ，用于密码哈希参数选择。')
p('提交前核对：补齐封面学院、班级、姓名和学号；结合本人实际工作补充个人贡献与双人手工测试记录；检查演示视频和命名；按课程平台要求提交代码包、Word/PDF 报告和 Demo Video。')
p('附 交付状态说明','h2')
p('本报告为可编辑交付草稿，功能描述依据当前实现。随附视频为自动化功能导览，采用脚本输入和示例账号资料，未将其冒充真人完整对局录屏。正式提交前建议两名真人按演示脚本完成一次完整对战并保留原始录屏。')
body.append(deepcopy(source[-1]))

changed={'word/document.xml':E.tostring(tree,encoding='UTF-8',xml_declaration=True,standalone=True),'word/_rels/document.xml.rels':E.tostring(rels,encoding='UTF-8',xml_declaration=True,standalone=True)}
dest=OUT/'领地争夺战课程项目报告待填写身份.docx'
with ZipFile(dest,'w',ZIP_DEFLATED) as result:
    for name,value in parts.items():result.writestr(name,changed.get(name,value))
    for name,value in new_parts.items():result.writestr(name,value)
with ZipFile(dest) as result:
    for name,value in parts.items():
        if name not in changed:assert result.read(name)==value, name
assert sha256(SOURCE.read_bytes()).hexdigest()=='67f8a335d7773b4ebd89098a89ab277d51e3e071ac0142eb93a3166be354c455'
assert len(tree.findall('.//w:sectPr',NS))==3
(TMP/'preservation-check.json').write_text(json.dumps({'source_unchanged':True,'source_sections':3,'final_sections':3,'preserved_parts':len(parts)-len(changed),'changed_parts':list(changed),'added_images':len(new_parts)},indent=2),encoding='utf-8')
print(dest)
