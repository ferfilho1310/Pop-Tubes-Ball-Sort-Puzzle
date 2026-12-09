import json, urllib.parse, sys, subprocess, os
from pathlib import Path
from playwright.sync_api import sync_playwright
D=Path('/home/claude/video_build'); data=json.load(open(D/'lvl.json'))
fmts={'vertical':(1080,1920),'quadrado':(1080,1080),'horizontal':(1920,1080)}
FPS=30; TOTAL=20
with sync_playwright() as p:
    b=p.chromium.launch()
    for name,(W,H) in fmts.items():
        pg=b.new_page(viewport={'width':W,'height':H})
        pg.goto((D/'video.html').as_uri()+'?'+urllib.parse.urlencode({'w':W,'h':H,'lang':'pt','data':json.dumps(data)}))
        pg.wait_for_selector('body[data-ready="1"]'); pg.wait_for_timeout(400)
        if name=='vertical': json.dump(pg.evaluate('window.TIMES'),open(D/'times.json','w'))
        tmp=D/f'tmp_{name}.mp4'
        ff=subprocess.Popen(['ffmpeg','-y','-loglevel','error','-f','image2pipe','-framerate',str(FPS),'-c:v','mjpeg','-i','-',
            '-c:v','libx264','-crf','18','-preset','veryfast','-pix_fmt','yuv420p','-r',str(FPS),str(tmp)],stdin=subprocess.PIPE)
        for f in range(FPS*TOTAL):
            pg.evaluate(f'draw({f/FPS})')
            ff.stdin.write(pg.screenshot(type='jpeg',quality=92))
        ff.stdin.close(); assert ff.wait()==0
        os.replace(tmp, D/f'silent_{name}.mp4'); pg.close(); print('ok',name,flush=True)
    b.close()
