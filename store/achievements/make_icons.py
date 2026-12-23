import math, cairocffi as cairo, sys
out = sys.argv[1]
S = 512

BALL = [(0.95,0.30,0.35),(0.25,0.62,0.98),(0.99,0.78,0.20),(0.30,0.82,0.45),(0.70,0.40,0.95)]

def hexc(h): return tuple(int(h[i:i+2],16)/255 for i in (1,3,5))

def bg(c, top, bot, ring):
    g = cairo.RadialGradient(S/2, S*0.38, 20, S/2, S/2, S*0.5)
    g.add_color_stop_rgb(0, *hexc(top)); g.add_color_stop_rgb(1, *hexc(bot))
    c.set_source_rgb(*hexc(bot)); c.paint()
    c.arc(S/2, S/2, 236, 0, 2*math.pi); c.set_source(g); c.fill()
    c.arc(S/2, S/2, 236, 0, 2*math.pi); c.set_line_width(14); c.set_source_rgb(*hexc(ring)); c.stroke()
    c.arc(S/2, S/2, 214, 0, 2*math.pi); c.set_line_width(4); c.set_source_rgba(1,1,1,0.25); c.stroke()

def ball(c, x, y, r, col):
    g = cairo.RadialGradient(x-r*0.35, y-r*0.4, r*0.1, x, y, r)
    g.add_color_stop_rgb(0, min(1,col[0]+0.35), min(1,col[1]+0.35), min(1,col[2]+0.35))
    g.add_color_stop_rgb(1, col[0]*0.75, col[1]*0.75, col[2]*0.75)
    c.arc(x, y, r, 0, 2*math.pi); c.set_source(g); c.fill()

def tube(c, cx, top, h, w, n, cols):
    r = w/2
    c.new_path()
    c.move_to(cx-r, top); c.line_to(cx-r, top+h-r); c.arc_negative(cx, top+h-r, r, math.pi, 0); c.line_to(cx+r, top)
    c.set_source_rgba(1,1,1,0.18); c.fill_preserve()
    c.set_line_width(9); c.set_source_rgba(1,1,1,0.92); c.stroke()
    br = r-12
    for i in range(n):
        ball(c, cx, top+h-r - i*(2*br+6), br, cols[i % len(cols)])
    c.rectangle(cx-r-10, top-8, w+20, 14); c.set_source_rgba(1,1,1,0.92); c.fill()

def star(c, x, y, R, col=(1,0.84,0.25)):
    c.new_path()
    for i in range(10):
        a = -math.pi/2 + i*math.pi/5; rr = R if i%2==0 else R*0.45
        (c.move_to if i==0 else c.line_to)(x+rr*math.cos(a), y+rr*math.sin(a))
    c.close_path()
    g = cairo.LinearGradient(x, y-R, x, y+R)
    g.add_color_stop_rgb(0, 1, 0.93, 0.5); g.add_color_stop_rgb(1, *col)
    c.set_source(g); c.fill_preserve(); c.set_line_width(6); c.set_line_join(cairo.LINE_JOIN_ROUND)
    c.set_source_rgba(0.55,0.35,0,0.6); c.stroke()

def flame(c, x, y, s, inner=True):
    def shape(k):
        c.new_path()
        c.move_to(x, y-120*s*k)
        c.curve_to(x+70*s*k, y-40*s*k, x+85*s*k, y+20*s*k, x+60*s*k, y+60*s*k)
        c.curve_to(x+35*s*k, y+95*s*k, x-35*s*k, y+95*s*k, x-60*s*k, y+60*s*k)
        c.curve_to(x-85*s*k, y+20*s*k, x-40*s*k, y-10*s*k, x-20*s*k, y-60*s*k)
        c.curve_to(x-5*s*k, y-30*s*k, x+5*s*k, y-80*s*k, x, y-120*s*k)
        c.close_path()
    shape(1)
    g = cairo.LinearGradient(x, y-120*s, x, y+90*s)
    g.add_color_stop_rgb(0, 1, 0.85, 0.2); g.add_color_stop_rgb(1, 0.95, 0.25, 0.1)
    c.set_source(g); c.fill()
    if inner:
        c.save(); c.translate(0, 30*s); shape(0.5); c.set_source_rgb(1, 0.95, 0.6); c.fill(); c.restore()

def calendar(c, x, y, w):
    h = w*0.9
    c.new_path(); r=24
    c.arc(x-w/2+r, y-h/2+r, r, math.pi, 1.5*math.pi); c.arc(x+w/2-r, y-h/2+r, r, 1.5*math.pi, 0)
    c.arc(x+w/2-r, y+h/2-r, r, 0, 0.5*math.pi); c.arc(x-w/2+r, y+h/2-r, r, 0.5*math.pi, math.pi); c.close_path()
    c.set_source_rgb(1,1,1); c.fill()
    c.rectangle(x-w/2, y-h/2+10, w, 52); c.set_source_rgb(0.95,0.33,0.38); c.fill()
    for dx in (-w/4, w/4):
        c.rectangle(x+dx-9, y-h/2-22, 18, 50); c.set_source_rgb(0.25,0.25,0.35); c.fill()
    c.new_path(); c.move_to(x-60, y+30); c.line_to(x-15, y+75); c.line_to(x+70, y-15)
    c.set_line_width(26); c.set_line_cap(cairo.LINE_CAP_ROUND); c.set_line_join(cairo.LINE_JOIN_ROUND)
    c.set_source_rgb(0.25,0.75,0.4); c.stroke()

def badge_num_dots(c, n, y=420):
    # small dots showing tier (no text)
    gap = 26; x0 = S/2 - (n-1)*gap/2
    for i in range(n):
        c.arc(x0+i*gap, y, 8, 0, 2*math.pi); c.set_source_rgba(1,1,1,0.9); c.fill()

def make(name, fn):
    surf = cairo.ImageSurface(cairo.FORMAT_RGB24, S, S); c = cairo.Context(surf)
    fn(c); surf.write_to_png(f"{out}/{name}.png")

def lvl(top, bot, ring, tubes, tier):
    def f(c):
        bg(c, top, bot, ring)
        xs = {1:[S/2], 2:[S/2-55, S/2+55], 3:[S/2-95, S/2, S/2+95]}[tubes]
        for i, x in enumerate(xs):
            cols = BALL[i:]+BALL[:i]
            tube(c, x, 120, 270, 84, 4, cols)
        badge_num_dots(c, tier, 432)
        if tier >= 4:
            star(c, S/2, 92, 34)
    return f

make("level_10", lvl("#7FD3FF", "#2B7BD8", "#1C5DB0", 1, 1))
make("level_50", lvl("#8CF0B0", "#25A65A", "#1B7D44", 2, 2))
make("level_100", lvl("#FFD27A", "#E8862A", "#B8621A", 3, 3))
make("level_500", lvl("#E2A8FF", "#8A3FD6", "#6526A8", 3, 4))
def legend(c):
    bg(c, "#FFF1A8", "#E0A820", "#A8780C")
    for i, x in enumerate([S/2-95, S/2, S/2+95]):
        tube(c, x, 140, 250, 80, 4, BALL[i:]+BALL[:i])
    star(c, S/2, 95, 46)
    star(c, S/2-110, 110, 24); star(c, S/2+110, 110, 24)
    badge_num_dots(c, 5, 432)
make("level_1000", legend)

def challenge(c):
    bg(c, "#FF9A9A", "#C8283A", "#961C2B")
    # crossed tubes with a lightning bolt
    c.save(); c.translate(S/2, S/2); c.rotate(-0.35); c.translate(-S/2, -S/2)
    tube(c, S/2-40, 130, 250, 80, 4, BALL); c.restore()
    c.save(); c.translate(S/2, S/2); c.rotate(0.35); c.translate(-S/2, -S/2)
    tube(c, S/2+40, 130, 250, 80, 4, BALL[2:]+BALL[:2]); c.restore()
    c.new_path(); c.move_to(S/2+20, 150); c.line_to(S/2-45, 275); c.line_to(S/2+5, 275)
    c.line_to(S/2-20, 380); c.line_to(S/2+55, 240); c.line_to(S/2+5, 240); c.close_path()
    c.set_source_rgb(1, 0.9, 0.25); c.fill_preserve(); c.set_line_width(6); c.set_source_rgb(0.6,0.35,0); c.stroke()
make("challenge_10", challenge)

def stars3(c):
    bg(c, "#9AE6FF", "#1E8FB8", "#156A8A")
    star(c, S/2, 220, 105); star(c, S/2-150, 290, 62); star(c, S/2+150, 290, 62)
    badge_num_dots(c, 3, 410)
make("three_stars_50", stars3)

def daily1(c):
    bg(c, "#B8F5C8", "#2E9E5A", "#1F7543")
    calendar(c, S/2, S/2+10, 250)
make("daily_first", daily1)

def streak7(c):
    bg(c, "#FFC58A", "#E5632A", "#B0461A")
    flame(c, S/2, 275, 1.25)
    badge_num_dots(c, 7, 430)
make("daily_streak_7", streak7)

def streak30(c):
    bg(c, "#6E5BD8", "#24145E", "#F2B630")
    flame(c, S/2, 265, 1.45)
    star(c, S/2-140, 150, 26); star(c, S/2+140, 150, 26); star(c, S/2+150, 330, 18); star(c, S/2-150, 330, 18)
make("daily_streak_30", streak30)
