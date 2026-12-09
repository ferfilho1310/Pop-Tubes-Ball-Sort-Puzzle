import json, urllib.parse
from pathlib import Path
from playwright.sync_api import sync_playwright
D=Path('/home/claude/video_build'); data=json.load(open(D/'lvl.json'))
sizes={'1200x628':(1200,628),'1200x1200':(1200,1200),'1200x1500':(1200,1500)}
moments={'a_ordenar':3.05,'b_vitoria':9.6,'c_dificil':13.0,'d_baixe':19.5}
with sync_playwright() as p:
    b=p.chromium.launch()
    for sn,(W,H) in sizes.items():
        pg=b.new_page(viewport={'width':W,'height':H})
        pg.goto((D/'video.html').as_uri()+'?'+urllib.parse.urlencode({'w':W,'h':H,'lang':'pt','data':json.dumps(data)}))
        pg.wait_for_selector('body[data-ready="1"]'); pg.wait_for_timeout(300)
        for mn,t in moments.items():
            pg.evaluate(f'draw({t})'); pg.screenshot(path=str(D/'ads'/f'pt_{sn}_{mn}.jpg'),type='jpeg',quality=92)
        pg.close()
    b.close()
