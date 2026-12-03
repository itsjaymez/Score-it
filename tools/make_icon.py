"""Generates the Score It logo (branding/logo.svg) and the Android adaptive icon vectors.
Run: python3 tools/make_icon.py"""
import math, os, re

MEEPLE = "M-.22 -.28L-.86 -.14Q-1 -.1 -.93 .06L-.44 .17L-.76 .86Q-.8 1 -.62 1H-.16L0 .62L.16 1H.62Q.8 1 .76 .86L.44 .17L.93 .06Q1 -.1 .86 -.14L.22 -.28Z"
C, R, DR, K = 256, 170, 27, 92
DOTS = [(34, '#E2553F'), (124, '#3E7BE6'), (214, '#E8A930'), (284, '#2FA572')]
TRAIL = (318, 34)  # the coral player's trail: from its home to where it was spun


def meeple(k, cx, cy):
    toks = re.findall(r'[MLQHZ]|-?\d*\.?\d+', MEEPLE)
    out, i, cmd = [], 0, None
    while i < len(toks):
        t = toks[i]
        if t in 'MLQHZ':
            cmd = t; out.append(t); i += 1; continue
        if cmd == 'H':
            out.append(f"{cx + float(t) * k:.1f}"); i += 1
        else:
            out.append(f"{cx + float(t) * k:.1f} {cy + float(toks[i + 1]) * k:.1f}"); i += 2
    hr, hy = .3 * k, cy - .6 * k
    head = f"M{cx - hr:.1f} {hy:.1f}A{hr:.1f} {hr:.1f} 0 1 1 {cx + hr:.1f} {hy:.1f}A{hr:.1f} {hr:.1f} 0 1 1 {cx - hr:.1f} {hy:.1f}Z"
    return ' '.join(out), head


def pt(a, r=R):
    a = math.radians(a)
    return C + r * math.sin(a), C - r * math.cos(a)


def arc(a0, a1, r=R):
    (x0, y0), (x1, y1) = pt(a0, r), pt(a1, r)
    sweep = (a1 - a0) % 360
    return f"M{x0:.1f} {y0:.1f}A{r} {r} 0 {1 if sweep > 180 else 0} 1 {x1:.1f} {y1:.1f}"


def circ(x, y, r, ry=None):
    ry = ry or r
    return f"M{x - r:.1f} {y:.1f}A{r:.1f} {ry:.1f} 0 1 1 {x + r:.1f} {y:.1f}A{r:.1f} {ry:.1f} 0 1 1 {x - r:.1f} {y:.1f}Z"


body, head = meeple(K, C, C + 2)
trail = arc(*TRAIL)
shadow = circ(C, C + K * 1.02 + 2, K * .8, K * .11)
ring = f"M{C} {C - R}A{R} {R} 0 1 1 {C} {C + R}A{R} {R} 0 1 1 {C} {C - R}"

svg = f'''<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 512 512" role="img" aria-label="Score It logo: a meeple inside a scoring ring">
<defs>
<linearGradient id="bg" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#1B1B20"/><stop offset="1" stop-color="#050506"/></linearGradient>
<radialGradient id="shine" cx=".35" cy=".3" r=".75"><stop offset="0" stop-color="#fff" stop-opacity=".38"/><stop offset=".55" stop-color="#fff" stop-opacity="0"/><stop offset="1" stop-color="#000" stop-opacity=".2"/></radialGradient>
<linearGradient id="mp" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#FFFFFF"/><stop offset="1" stop-color="#E6E1D6"/></linearGradient>
</defs>
<rect width="512" height="512" rx="116" fill="url(#bg)"/>
<path d="{ring}" fill="none" stroke="#202025" stroke-width="58"/>
<circle cx="{C}" cy="{C}" r="{R + 29}" fill="none" stroke="#fff" stroke-opacity=".1" stroke-width="2"/>
<circle cx="{C}" cy="{C}" r="{R - 29}" fill="none" stroke="#fff" stroke-opacity=".1" stroke-width="2"/>
<path d="{trail}" fill="none" stroke="#E2553F" stroke-opacity=".42" stroke-width="{DR * 2}" stroke-linecap="round"/>
''' + ''.join(f'<circle cx="{pt(a)[0]:.1f}" cy="{pt(a)[1]:.1f}" r="{DR}" fill="{c}"/><circle cx="{pt(a)[0]:.1f}" cy="{pt(a)[1]:.1f}" r="{DR}" fill="url(#shine)"/>\n' for a, c in DOTS) + f'''<path d="{shadow}" fill="#000" fill-opacity=".45"/>
<path d="{body}" fill="url(#mp)"/>
<path d="{head}" fill="url(#mp)"/>
</svg>
'''

root = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
os.makedirs(os.path.join(root, 'branding'), exist_ok=True)
open(os.path.join(root, 'branding/logo.svg'), 'w').write(svg)

# Adaptive icon: 108dp canvas, art kept inside the 66dp safe circle.
s = 64 / (2 * (R + DR + 6)); tx = 54 - C * s
def vpath(d, **kw):
    return '    <path android:pathData="%s" %s/>\n' % (d, ' '.join(f'android:{k}="{v}"' for k, v in kw.items()))
head_xml = ('<?xml version="1.0" encoding="utf-8"?>\n'
            '<vector xmlns:android="http://schemas.android.com/apk/res/android"\n'
            '    android:width="108dp" android:height="108dp" android:viewportWidth="108" android:viewportHeight="108">\n'
            f'  <group android:translateX="{tx:.3f}" android:translateY="{tx:.3f}" android:scaleX="{s:.5f}" android:scaleY="{s:.5f}">\n')
tail = '  </group>\n</vector>\n'
none = "#00000000"
fg = head_xml + vpath(ring, strokeColor="#202025", strokeWidth="58", fillColor=none)
for rr in (R + 29, R - 29):
    fg += vpath(f"M{C} {C - rr}A{rr} {rr} 0 1 1 {C} {C + rr}A{rr} {rr} 0 1 1 {C} {C - rr}", strokeColor="#1AFFFFFF", strokeWidth="2", fillColor=none)
fg += vpath(trail, strokeColor="#6BE2553F", strokeWidth=str(DR * 2), strokeLineCap="round", fillColor=none)
for a, c in DOTS:
    x, y = pt(a)
    fg += vpath(circ(x, y, DR), fillColor=c) + vpath(circ(x - DR * .18, y - DR * .22, DR * .55), fillColor="#33FFFFFF")
fg += vpath(shadow, fillColor="#73000000") + vpath(body, fillColor="#F7F4EC") + vpath(head, fillColor="#F7F4EC") + tail
mono = head_xml + vpath(ring, strokeColor="#FFFFFFFF", strokeWidth="14", fillColor=none)
for a, c in DOTS:
    x, y = pt(a); mono += vpath(circ(x, y, DR), fillColor="#FFFFFFFF")
mono += vpath(body, fillColor="#FFFFFFFF") + vpath(head, fillColor="#FFFFFFFF") + tail
d = os.path.join(root, 'app/src/main/res/drawable'); os.makedirs(d, exist_ok=True)
open(os.path.join(d, 'ic_launcher_foreground.xml'), 'w').write(fg)
open(os.path.join(d, 'ic_launcher_monochrome.xml'), 'w').write(mono)
print('Wrote branding/logo.svg and the adaptive icon vectors')
