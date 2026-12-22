"""Run with Python 3 and fonttools. Glyph outlines keep SVG images self-contained."""
from pathlib import Path
from html import escape
from fontTools.ttLib import TTFont
from fontTools.pens.svgPathPen import SVGPathPen

root = Path(__file__).resolve().parents[1]
assets = root / 'docs/assets'
fonts = [TTFont(root / 'app/src/main/res/font' / (name + '.ttf'))
         for name in ('space_grotesk_regular', 'space_grotesk_medium', 'instrument_serif_regular')]
ground, card, raised = '#121110', '#1A1817', '#221E1D'
line, border, ink, mid, coral = '#2A2624', '#332E2B', '#F5F1EE', '#A39D98', '#ED6A5A'
glyphs = {}


def label(x, y, value, size=25, color=ink, face=0, limit=830, track=0):
    font = fonts[face]
    scale = size / font['head'].unitsPerEm
    shapes = font.getGlyphSet()
    cursor, uses = 0, []
    for char in value:
        key = f'g{face}_{ord(char)}'
        glyph = shapes[font.getBestCmap()[ord(char)]]
        if char != ' ':
            if key not in glyphs:
                pen = SVGPathPen(shapes)
                glyph.draw(pen)
                glyphs[key] = f'<path id="{key}" d="{pen.getCommands()}"/>'
            uses.append(f'<use href="#{key}" x="{cursor:.0f}"/>')
        cursor += glyph.width + track / scale
    assert cursor * scale <= limit, (value, cursor * scale, limit)
    return (f'<g aria-label="{escape(value)}" fill="{color}" '
            f'transform="translate({x} {y}) scale({scale:.7f} {-scale:.7f})">'
            + ''.join(uses) + '</g>\n')


def rect(x, y, w, h, fill=card, radius=20, edge=border):
    return (f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="{radius}" '
            f'fill="{fill}" stroke="{edge}" stroke-width="1.5"/>\n')


def save(name, height, title, body, defs=''):
    data = f"""<svg xmlns="http://www.w3.org/2000/svg" width="900" height="{height}" viewBox="0 0 900 {height}" role="img">
<title>{title}</title>
<defs>{defs}
{chr(10).join(glyphs.values())}
</defs>
<rect width="900" height="{height}" rx="24" fill="{ground}"/>
{body}</svg>
"""
    (assets / (name + '.svg')).write_text(data, encoding='utf8')
    glyphs.clear()


def node(x, y, title, detail):
    return (rect(x, y, 362, 112)
            + label(x+20, y+46, title, 29, ink, 1, 322)
            + label(x+20, y+85, detail, 24, mid, 0, 322))


def flow(path, kind='data'):
    attr = {'sync': 'marker-start="url(#sync)"', 'auth': 'stroke-dasharray="7 7"', 'data': ''}[kind]
    color = coral if kind == 'sync' else mid
    return f'<path d="{path}" stroke="{color}" stroke-width="2.5" fill="none" {attr} marker-end="url(#{kind})"/>\n'


def architecture():
    markers = ''.join(f'<marker id="{k}" markerWidth="9" markerHeight="10" refX="7" refY="5" orient="auto-start-reverse"><path d="M2 1L7 5L2 9" stroke="{c}" stroke-width="1.2" fill="none"/></marker>'
                      for k,c in [('data',mid), ('sync',coral), ('auth',mid)])
    a = label(36, 73, 'How Scrolla moves data', 60, ink, 2)
    for x,kind,title in [(38,'data','Data'),(253,'sync','Sync'),(474,'auth','Account context')]:
        a += flow(f'M{x} 125h57', kind) + label(x+77,133,title,25)
    for y,title in [(194,'EVENT PROCESSING'),(417,'LOCAL STORAGE + UI'),(640,'SYNC + AUTH')]:
        a += label(36,y,title,22,mid,1,410,2)
    a += node(36,219,'Accessibility service','Vertical scroll events')
    a += node(502,219,'ScrollDelta','Filter position resets')
    a += node(502,442,'Room','Day, app and hour totals')
    a += node(36,442,'Compose + widgets','Insights and standings')
    a += node(36,665,'Cloud Firestore','Daily backups + groups')
    a += node(502,665,'SyncEngine','App + WorkManager')
    a += node(502,834,'Firebase Auth','Signed-in account')
    a += flow('M400 275H497') + flow('M683 333V437')
    a += flow('M500 498H403') + flow('M350 663V559')
    a += flow('M683 559V660','sync') + flow('M403 721H497','sync')
    a += flow('M683 832V782','auth')
    a += label(36,857,'Local detail',29,ink,1)
    a += label(36,899,'Per-app and hourly history',25,mid)
    a += label(36,934,'stays out of group scores.',25,mid)
    save('architecture',986,'Scrolla system architecture',a,markers)


def measurement(animated):
    defs = '<clipPath id="window"><rect x="58" y="192" width="218" height="368" rx="14"/></clipPath>'
    if animated:
        defs += """<style>
@media (prefers-reduced-motion:no-preference) {
  #strip {animation:move 7s ease-in-out infinite}
  #position {animation:travel 7s ease-in-out infinite}
  @keyframes move {0%,15%{transform:translateY(0)}70%,100%{transform:translateY(-272px)}}
  @keyframes travel {0%,15%{transform:translateY(0)}70%,100%{transform:translateY(272px)}}
  #sample {animation:restart 7s linear infinite}
  @keyframes restart {0%,100%{opacity:.45}7%,89%{opacity:1}}
}
</style>"""
    s = label(36,74,'How far did the content move?',57,ink,2)
    s += label(36,124,'One vertical scroll  /  400 pixels per inch',27,mid)
    s += rect(36,160,262,432,card,34) + rect(58,192,218,368,raised,14)
    s += '<g clip-path="url(#window)"><g id="sample"><g id="strip">'
    for i in range(5):
        y = 207 + i*136
        s += rect(74,y,186,115,card,10,line)
        s += rect(88,y+14,158,48,('#63423A',border,'#725746',border,'#50322E')[i],6,line)
        s += rect(88,y+76,138,7,mid,3,line) + rect(88,y+93,98,6,border,3,line)
    s += '</g></g></g>'
    s += f'<path d="M328 240V512" stroke="{mid}" stroke-width="2"/>'
    for i in range(13):
        s += f'<path d="M328 {240+i*272/12:.2f}h{20 if i%3==0 else 10}" stroke="{mid}" stroke-width="2"/>'
    s += f'<circle id="position" cx="328" cy="240" r="7" fill="{coral}"/>'
    s += label(314,207,'200 px',25) + label(312,556,'1,400 px',25)
    s += f'<path d="M392 244V505m-9 -12l9 12 9 -12" stroke="{coral}" stroke-width="3" fill="none"/>'
    s += label(468,206,'ACCEPTED CHANGE',22,mid,1,385,2)
    s += label(468,254,'1,400 − 200 = 1,200 px',30,ink,1,390)
    s += label(468,318,'1,200 ÷ 400 = 3 inches',29,ink,0,390)
    s += label(468,364,'3 × 2.54 cm per inch',29,ink,0,390)
    s += label(462,509,'7.62 cm',116,coral,2,405)
    s += label(468,557,'Estimated content travel',28,mid,0,390)
    s += label(36,659,'The page moves up as its scroll position increases.',29,ink,0,830)
    s += label(36,702,'Schematic of page movement. Finger travel is not measured.',25,mid)
    save('measurement-animated' if animated else 'measurement',743,
         'Accepted content movement of 1,200 pixels at 400 DPI equals 7.62 cm',s,defs)


if __name__ == '__main__':
    architecture()
    measurement(False)
    measurement(True)
