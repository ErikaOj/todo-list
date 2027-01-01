import html, pathlib, subprocess, tempfile
from reportlab.pdfgen import canvas
from reportlab.lib.utils import simpleSplit
from pypdf import PdfWriter
from stories import STORIES
from model import CLASSES, RELATIONS
ROOT = pathlib.Path(__file__).resolve().parent.parent
DS, DM, PDF = ROOT/"domain-story", ROOT/"domain-model", ROOT/"pdf"
for d in (DS, DM, PDF): d.mkdir(exist_ok=True)
W, H = 842, 595
SYS = "To-Do Application"

def actor(c, x, y, name, system=False):
    c.setLineWidth(1.4)
    if system:
        c.rect(x-17, y-8, 34, 26); c.line(x, y-8, x, y-15); c.line(x-11, y-15, x+11, y-15)
    else:
        c.circle(x, y+17, 7); c.line(x, y+10, x, y-5); c.line(x-12, y+4, x+12, y+4)
        c.line(x, y-5, x-10, y-18); c.line(x, y-5, x+10, y-18)
    c.setFont("Helvetica-Bold", 9)
    for i, t in enumerate(simpleSplit(name, "Helvetica-Bold", 9, 80)): c.drawCentredString(x, y-30-11*i, t)
    c.setLineWidth(0.8)

def workobj(c, x, y, text):
    w, h = 136, 42; l, b = x-w/2, y-h/2
    c.setFillColorRGB(1, .97, .85); p = c.beginPath()
    p.moveTo(l, b); p.lineTo(l+w, b); p.lineTo(l+w, b+h-9); p.lineTo(l+w-9, b+h); p.lineTo(l, b+h); p.close()
    c.drawPath(p, fill=1, stroke=1); c.setFillColorRGB(0, 0, 0)
    lines = simpleSplit(text, "Helvetica", 8.5, w-12); assert len(lines) <= 4, text
    for i, t in enumerate(lines):
        c.setFont("Helvetica", 8.5); c.drawCentredString(x, y+(len(lines)-1)*4.75-i*9.5-3, t)

def arrow(c, x1, y, x2):
    c.line(x1, y, x2, y); d = 1 if x2 > x1 else -1
    p = c.beginPath(); p.moveTo(x2, y); p.lineTo(x2-6*d, y+3); p.lineTo(x2-6*d, y-3); p.close(); c.drawPath(p, fill=1)

def label(c, x1, x2, y, text, num=None):
    lo, hi = min(x1, x2), max(x1, x2)
    if num is not None:
        cx = lo+9
        c.setFillColorRGB(.12, .3, .6); c.circle(cx, y+9, 7.5, fill=1, stroke=0)
        c.setFillColorRGB(1, 1, 1); c.setFont("Helvetica-Bold", 8); c.drawCentredString(cx, y+6.2, str(num))
        c.setFillColorRGB(0, 0, 0); lo += 19
    lines = simpleSplit(text, "Helvetica", 8.5, hi-lo-2)
    c.setFont("Helvetica", 8.5)
    for i, t in enumerate(lines): c.drawCentredString((lo+hi)/2, y+4+(len(lines)-1-i)*9, t)

HX, SX, EL, ER, AX, BX = 50, 792, 118, 724, 305, 535
def page(c, st, sc):
    c.setFont("Helvetica-Bold", 14); c.drawString(30, H-32, f"US{st['no']:02d} {st['title']}")
    kind = "Main success flow" if sc["code"].startswith("M") else f"Alternative flow {sc['code']}"
    c.setFont("Helvetica", 11); c.drawString(30, H-49, f"{kind}: {sc['title']}")
    c.setFont("Helvetica-Oblique", 9); c.drawString(30, H-63, f"Precondition: {sc['pre']}")
    n = len(sc["steps"]); gap = min(64, 440/max(n, 1)); top = H-100
    mid = top-(n-1)*gap/2
    actor(c, HX, mid, sc["human"]); actor(c, SX, mid, SYS, True)
    for i, (a, verb, obj, prep, tgt) in enumerate(sc["steps"]):
        y = top-i*gap; c.setStrokeColorRGB(.25, .25, .25)
        def fan(side):
            c.setStrokeColorRGB(.6, .6, .6)
            c.line(HX+22 if side == "H" else SX-22, mid, EL if side == "H" else ER, y)
            c.setStrokeColorRGB(.2, .2, .2)
        if a == "H":
            assert tgt == "S" or tgt is None or tgt != "H"
            fan("H"); workobj(c, AX, y, obj); arrow(c, EL, y, AX-68); label(c, EL, AX-68, y, verb, i+1)
            if tgt == "S": fan("S"); arrow(c, AX+68, y, ER); label(c, AX+68, AX+140, y, prep)
            elif tgt: workobj(c, BX, y, tgt); arrow(c, AX+68, y, BX-68); label(c, AX+68, BX-68, y, prep)
        else:
            fan("S"); workobj(c, BX, y, obj); arrow(c, ER, y, BX+68); label(c, BX+68, ER, y, verb, i+1)
            if tgt == "H": fan("H"); arrow(c, BX-68, y, EL); label(c, BX-140, BX-68, y, prep)
            elif tgt: workobj(c, AX, y, tgt); arrow(c, BX-68, y, AX+68); label(c, AX+68, BX-68, y, prep)
    c.setStrokeColorRGB(0, 0, 0); c.setFont("Helvetica-Bold", 9); c.drawString(30, 28, "Outcome: " + sc["outcome"])
    c.showPage()

def puml(st, sc):
    out = [f"@startuml US{st['no']:02d}_{sc['code']}", "left to right direction",
           f"title US{st['no']:02d} {st['title']} - {sc['code']}: {sc['title']}",
           f'actor "{sc["human"]}" as H', f'actor "{SYS}" as S <<system>>']
    k = 0
    def node(t):
        nonlocal k; k += 1; out.append(f'file "{t}" as o{k}'); return f"o{k}"
    for i, (a, verb, obj, prep, tgt) in enumerate(sc["steps"]):
        o = node(obj); out.append(f"{a} --> {o} : {i+1}. {verb}")
        if tgt: out.append(f"{o} --> {tgt if tgt in ('H','S') else node(tgt)} : {prep}")
    out += [f"legend bottom\n  Precondition: {sc['pre']}\n  Outcome: {sc['outcome']}\nendlegend", "@enduml"]
    return "\n".join(out)

LEGEND = dict(no=0, title="Notation Legend", scenarios=[])
def legend():
    p = PDF/"US00-legend.pdf"; c = canvas.Canvas(str(p), pagesize=(W, H))
    c.setFont("Helvetica-Bold", 15); c.drawString(30, H-35, "Domain Storytelling - Notation Legend")
    actor(c, 70, 480, "Human actor (Guest / User)"); actor(c, 70, 370, "Software system actor", True)
    workobj(c, 70, 270, "Work object"); arrow(c, 35, 200, 110); label(c, 35, 110, 200, "activity", 1)
    rows = [(485, "Who acts. The role (Guest or User) is part of the name. Drawn once per diagram."),
      (375, "The application, shown as an actor so its responses and checks are visible."),
      (270, "A thing that is handled: form, message, task, list. It may be repeated per sentence."),
      (205, "Numbered interaction. Numbers give the order; arrowheads give the direction."),
      (160, "Sentence form: actor - [n] verb -> work object - preposition -> actor or second work object."),
      (140, "Grey lines only connect an actor to the start or end of its sentences."),
      (120, "One diagram per page: M, M2 = success flows; A1, A2, ... = alternatives; NF = Not Found; G = guest."),
      (100, "Each scenario is self-contained and numbered from 1. 'Outcome' states the resulting state.")]
    c.setFont("Helvetica", 11)
    for y, t in rows: c.drawString(150, y, t)
    c.showPage(); c.save(); return p

def class_diagram():
    e = html.escape
    fill = {"entity, aggregate root": "#dbe9ff", "entity": "#dbe9ff", "enumeration": "#e4f5e0", "read model": "#f0f0f0", "interface": "#f3e5ff", "sealed interface": "#f3e5ff"}
    dot = ['digraph M { rankdir=TB; nodesep=0.3; ranksep=0.9; node [shape=plain, fontname="Helvetica", fontsize=10]; edge [fontname="Helvetica", fontsize=9];']
    pu = ["@startuml DomainModel", "skinparam classAttributeIconSize 0", "hide empty members"]
    for n, (st, fs, ms) in CLASSES.items():
        rows = f'<TR><TD BGCOLOR="{fill.get(st.replace(", immutable", ""), "#fff4d6")}">&#171;{e(st)}&#187;<BR/><B>{n}</B></TD></TR>'
        for group in (fs, ms):
            if group: rows += '<TR><TD ALIGN="LEFT" BALIGN="LEFT">' + "<BR/>".join(e(x) for x in group) + '<BR/></TD></TR>'
        dot.append(f'{n} [label=<<TABLE BORDER="0" CELLBORDER="1" CELLSPACING="0" CELLPADDING="4">{rows}</TABLE>>];')
        kw = "enum" if st == "enumeration" else "interface" if "interface" in st else "class"
        body = [x.replace("{static}", "").rstrip() if "{static}" not in x else "{static} " + x.replace(" {static}", "") for x in fs+ms]
        pu.append(f'{kw} {n} <<{st}>> {{\n  ' + "\n  ".join(body) + "\n}")
    for a, b, k, lab, m1, m2 in RELATIONS:
        style = {"assoc": "arrowhead=vee", "compose": "dir=back, arrowtail=diamond", "attr": 'arrowhead=vee, color="#888888"', "use": "style=dashed, arrowhead=vee", "impl": "dir=back, arrowtail=empty, style=dashed"}[k]
        extra = (f', taillabel="{m1}"' if m1 else "") + (f', headlabel="{m2}"' if m2 else "")
        dot.append(f'{a} -> {b} [{style}, label="{lab}"{extra}];')
        arr = {"assoc": "-->", "compose": "*--", "attr": "-->", "use": "..>", "impl": "<|.."}[k]
        pu.append(f'{a} {chr(34)+m1+chr(34)+" " if m1 else ""}{arr} {chr(34)+m2+chr(34)+" " if m2 else ""}{b}' + (f" : {lab}" if lab else ""))
    dot.append("}"); pu.append("@enduml")
    (DM/"domain-class-diagram.puml").write_text("\n".join(pu)+"\n")
    (DM/"domain-class-diagram.dot").write_text("\n".join(dot)+"\n")
    p = PDF/"domain-class-diagram.pdf"
    subprocess.run(["dot", "-Tpdf", str(DM/"domain-class-diagram.dot"), "-o", str(p)], check=True)
    with tempfile.TemporaryDirectory(prefix="domain-design-") as tmp:
        subprocess.run(["dot", "-Tpng", "-Gdpi=90", str(DM/"domain-class-diagram.dot"), "-o", str(pathlib.Path(tmp)/"class.png")], check=True)
    return p

parts = [legend()]
(DS/"US00-legend.puml").write_text('@startuml Legend\nleft to right direction\nactor "Human actor" as H\nactor "Software system" as S <<system>>\nfile "Work object" as o1\nH --> o1 : 1. activity\no1 --> S : preposition\n@enduml\n')
for st in STORIES:
    name = f"US{st['no']:02d}-{st['slug']}"
    (DS/f"{name}.puml").write_text("\n\n".join(puml(st, s) for s in st["scenarios"])+"\n")
    p = PDF/f"{name}.pdf"; c = canvas.Canvas(str(p), pagesize=(W, H))
    for s in st["scenarios"]: page(c, st, s)
    c.save(); parts.append(p)
parts.append(class_diagram())
m = PdfWriter()
for p in parts:
    m.append(str(p), outline_item=p.stem)
m.write(str(PDF/"all-diagrams.pdf"))
print("stories", len(STORIES), "scenarios", sum(len(s["scenarios"]) for s in STORIES), "pages", len(m.pages))
