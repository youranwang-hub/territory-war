"""Compose a labelled automated feature guide from actual Swing renders and scripted inputs."""
from pathlib import Path
import sys, subprocess
from PIL import Image, ImageDraw, ImageFont

ROOT=Path(__file__).resolve().parent.parent
sys.path.insert(0,str(ROOT/'build/video-deps'))
import imageio_ffmpeg
OUT=ROOT/'output/demo';OUT.mkdir(parents=True,exist_ok=True)
FONT='C:/Windows/Fonts/simhei.ttf'
titlefont=ImageFont.truetype(FONT,34);bodyfont=ImageFont.truetype(FONT,25);small=ImageFont.truetype(FONT,20)
width,height=1280,960;fps=10
scenes=[
 (0,5,'领地争夺战 Territory War','Java 17 双人网络游戏 · 课程项目功能导览','build/report/architecture.png'),
 (5,11,'账号与在线大厅','两个不同账号登录；支持好友房间和竞技快速匹配','build/network-form.png'),
 (11,31,'核心玩法与技能','本段由脚本发送方向和技能输入，实际核心引擎逐帧计算',None),
 (31,38,'个人资料与称号','SQLite 持久化账号、有效场次、积分和佩戴称号','build/account-tab-1.png'),
 (38,45,'竞技积分与排行榜','竞技局计算 Elo；好友局记录战绩、不改变积分','build/account-tab-3.png'),
 (45,52,'成就徽章与解锁称号','示例资料用于展示界面，不代表真人竞技成绩','build/account-tab-4.png'),
 (52,60,'领地占比趋势','服务端每秒记录面积，历史战报仅对局参与者可读取','build/analysis-screen.png'),
 (60,68,'移动热力图与关键事件','记录实际到访和技能、圈地、死亡等事件，不提供完整回放','build/analysis-detail-1.png'),
 (68,76,'Word PDF Excel 文件读写','程序可导出战报并只读预览文件，预览不修改账号数据','build/export-check/pdf-page-1.png'),
 (76,84,'异常处理与真实网络验证','15 秒重连测试已通过：冻结状态、原席位恢复、超时判负','build/analysis-detail-2.png'),
 (84,90,'交付与启动','服务端：run.ps1 -Mode server；客户端：run.ps1 -Mode client','build/network-form.png')]
images={path:Image.open(ROOT/path).convert('RGB') for *_,path in scenes if path}
command=[imageio_ffmpeg.get_ffmpeg_exe(),'-hide_banner','-loglevel','error','-y','-f','rawvideo','-pix_fmt','rgb24','-s',f'{width}x{height}','-r',str(fps),'-i','-', '-stream_loop','-1','-i',str(ROOT/'build/export-check/original-music.wav'),'-map','0:v','-map','1:a','-t','90','-c:v','libx264','-preset','fast','-crf','23','-pix_fmt','yuv420p','-c:a','aac','-b:a','96k','-movflags','+faststart',str(OUT/'领地争夺战自动化功能导览.mp4')]
process=subprocess.Popen(command,stdin=subprocess.PIPE)
try:
    for frame in range(900):
        time=frame/fps;scene=next(s for s in scenes if s[0]<=time<s[1]);_,_,title,subtitle,path=scene
        source=images[path] if path else Image.open(ROOT/'build/demo-frames'/f'frame-{frame-110:03d}.png').convert('RGB')
        canvas=Image.new('RGB',(width,height),'#f4f7fb');draw=ImageDraw.Draw(canvas)
        draw.text((35,18),title,font=titlefont,fill='#173552');draw.text((35,62),subtitle,font=small,fill='#33465c')
        image=source.copy();image.thumbnail((1210,770),Image.Resampling.LANCZOS);canvas.paste(image,((width-image.width)//2,100+(770-image.height)//2))
        draw.rectangle((0,885,width,height),fill='#173552');draw.text((30,901),'自动化演示 · 示例数据 · 非真人完整对局录屏',font=bodyfont,fill='white');draw.text((1135,906),f'{time:04.1f}s',font=small,fill='white')
        process.stdin.write(canvas.tobytes())
        if frame%100==0:print(f'video frame {frame}/900',flush=True)
finally:process.stdin.close()
if process.wait()!=0:raise RuntimeError('Video encoding failed')
print(OUT/'领地争夺战自动化功能导览.mp4')
