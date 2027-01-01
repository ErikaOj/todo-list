#!/usr/bin/env python3
import pathlib, re, shutil, subprocess, tempfile
from pypdf import PdfWriter
from reportlab.pdfgen import canvas
OUT = pathlib.Path(__file__).resolve().parent
SRC = OUT.parents[1] / 'src/main/java'

def esc(t): return t.replace('&', '&amp;').replace('<', '&lt;').replace('>', '&gt;')

def compile_and_reflect():
    javac = [shutil.which('javac')] if shutil.which('javac') else ['java', '-m', 'jdk.compiler/com.sun.tools.javac.Main']
    with tempfile.TemporaryDirectory() as tmp:
        sources = [str(f) for f in SRC.rglob('*.java')] + [str(OUT / 'Reflect.java')]
        subprocess.run(javac + ['-parameters', '-encoding', 'utf-8', '-d', tmp] + sources, check=True)
        text = subprocess.run(['java', '-cp', tmp, 'Reflect', tmp], check=True, capture_output=True, text=True).stdout
    classes = {}
    for row in (line.split('\t') for line in text.splitlines()):
        if row[0] == 'C':
            classes[row[1]] = dict(pkg=row[2], kind=row[3], outer=row[4], sup=row[5], impl=[i for i in row[6].split(',') if i], fields=[], methods=[])
        elif row[0] == 'F': classes[row[1]]['fields'].append(tuple(row[2:5]))
        else: classes[row[1]]['methods'].append(row[2])
    return classes

classes = compile_and_reflect()

def relations():
    result = [('User', 'TodoList', 'arrowhead=vee, penwidth=1.6', 'owns (TodoList.ownerId)', '1', '0..*')]
    for n, c in classes.items():
        if c['sup'] in classes: result.append((n, c['sup'], 'arrowhead=empty', '', '', ''))
        for i in c['impl']:
            if i in classes: result.append((n, i, 'style=dashed, arrowhead=empty', '', '', ''))
        if c['outer']: result.append((n, c['outer'], 'arrowhead=odot', 'nested in', '', ''))
        if c['kind'] == 'enum': continue
        for _, field, t in c['fields']:
            held = t.split(',', 1)[1] if t.startswith('Map<') else t
            for ref in re.findall(r'[\w.]+', held):
                if ref not in classes or ref == n: continue
                optional = t.startswith('Optional<') or (n, field) in (('Task', 'dueDate'), ('Session', 'currentUser'))
                mult = '0..*' if re.match(r'(Map|List)<', t) else '0..1' if optional else '1'
                if (n, ref) == ('TodoList', 'Task'):
                    result.append((n, ref, 'dir=back, arrowtail=diamond', field, '1', mult))
                else:
                    result.append((n, ref, 'arrowhead=vee, color="#777777"', field, '', mult))
    linked = {(a, b) for a, b, *_ in result}
    for n, c in classes.items():
        if c['pkg'] == 'model' and n not in ('OverdueTask', 'ListSummary', 'PasswordHasher'): continue
        used = {r for m in c['methods'] for r in re.findall(r'[A-Z][\w.]*', m) if r in classes and r != n}
        for ref in sorted(used):
            if (n, ref) not in linked and (ref, n) not in linked:
                result.append((n, ref, 'style=dotted, arrowhead=vee, color="#999999"', '', '', ''))
    for ref in ('CommandLineInterface', 'ConsoleIO', 'AuthService', 'TodoListService', 'TaskService', 'Session', 'OwnedLists',
                'Pbkdf2PasswordHasher', 'InMemoryUserRepository', 'InMemoryTodoListRepository'):
        result.append(('Main', ref, 'style=dotted, arrowhead=vee, color="#999999"', 'creates', '', ''))
    return result

def box(name, full):
    c = classes[name]
    st = '' if c['kind'] == 'class' else f'&#171;{c["kind"]}&#187;<BR/>'
    rows = f'<TR><TD BGCOLOR="{"#e8f0fe" if full else "#f2f2f2"}">{st}<B>{name}</B></TD></TR>'
    if full:
        fields = [f'{v}{nm}: {t}' if t else nm for v, nm, t in c['fields']]
        for group in (fields, c['methods']):
            if group: rows += '<TR><TD ALIGN="LEFT" BALIGN="LEFT">' + '<BR/>'.join(map(esc, group)) + '<BR/></TD></TR>'
    return f'"{name}" [label=<<TABLE BORDER="0" CELLBORDER="1" CELLSPACING="0">{rows}</TABLE>>];'

HEAD = 'nodesep=0.25; ranksep=0.9; labelloc=t; fontname="Helvetica"; node [shape=plain, fontname="Helvetica", fontsize=10]; edge [fontname="Helvetica", fontsize=9];'

def edge(r):
    a, b, style, label, tail, head = r
    extra = ''.join(f', {k}="{v}"' for k, v in (('label', label), ('taillabel', tail), ('headlabel', head)) if v)
    return f'"{a}" -> "{b}" [{style}{extra}];'

CORE = ['User', 'TodoList', 'Task', 'TaskChanges', 'DueDateChange', 'DueDateChange.Keep', 'DueDateChange.Remove',
        'DueDateChange.SetTo', 'ListSummary', 'OverdueTask', 'PasswordHasher']

def overview():
    d = [f'digraph Overview {{ rankdir=LR; label="Class diagram: overview (members are in the detail views)"; {HEAD}']
    main_model = ('User', 'TodoList', 'Task', 'PasswordHasher')
    shown = {n for n, c in classes.items() if not c['outer'] and (c['pkg'] != 'model' or n in main_model)}
    for pkg in ('app', 'ui', 'service', 'repository', 'model'):
        d.append(f'subgraph cluster_{pkg} {{ label="package {pkg}";')
        d += [box(n, False) for n, c in classes.items() if c['pkg'] == pkg and n in shown]
        d.append('}')
    d += [edge(r) for r in relations() if r[0] in shown and r[1] in shown]
    return '\n'.join(d + ['}'])

def in_package(*packages): return [n for n, c in classes.items() if c['pkg'] in packages]

VIEWS = {
    'model': ('domain entities, edit request and read models', CORE),
    'values': ('value objects, enums and exceptions', [n for n in in_package('model') if n not in CORE]),
    'service': ('service layer', in_package('service')),
    'repository': ('repository layer', in_package('repository')),
    'ui': ('ui and app layers', in_package('ui', 'app')),
}

def view(title, members):
    rels = [r for r in relations() if r[0] in members]
    others = sorted({r[1] for r in rels} - set(members))
    d = [f'digraph View {{ rankdir=LR; label="Class diagram: {title}"; {HEAD}']
    d += [box(n, True) for n in members] + [box(n, False) for n in others] + [edge(r) for r in rels]
    if 'User' in members and 'TodoList' not in members: d.append(box('TodoList', False))
    return '\n'.join(d + ['}'])

def obj(i, title, *values): return f'{i} [shape=record, label="{{<u>{title}|{"".join(v + chr(92) + "l" for v in values)}}}"];'.replace('<u>', '')

OBJECT = '\n'.join(['digraph Objects { rankdir=LR; label="Object diagram: snapshot while user ali is logged in (today = 2027-01-10)"; labelloc=t; node [fontname="Helvetica"]; edge [fontname="Helvetica"];',
    obj('s', 'session : Session', 'currentUser = u1'), obj('u1', 'u1 : User', 'id = UserId(1)', 'username = Username(ali)', 'passwordHash = PasswordHash(***)'),
    obj('l1', 'work : TodoList', 'id = ListId(1)', 'ownerId = UserId(1)', 'name = ListName(Work)'), obj('l2', 'home : TodoList', 'id = ListId(2)', 'ownerId = UserId(1)', 'name = ListName(Home)'),
    obj('t1', 't1 : Task', 'id = TaskId(1)', 'title = TaskTitle(Report)', 'priority = HIGH', 'dueDate = DueDate(2027-01-15)', 'status = INCOMPLETE'),
    obj('t2', 't2 : Task', 'id = TaskId(2)', 'title = TaskTitle(Email)', 'priority = LOW', 'dueDate = null', 'status = COMPLETED'),
    's -> u1 [label="currentUser"]; u1 -> l1 [label="owns", arrowhead=none]; u1 -> l2 [label="owns", arrowhead=none]; l1 -> t1 [label="contains"]; l1 -> t2 [label="contains"]; }'])

ACTIVITY = '''digraph Activity { label="Activity diagram: Edit Task (US9)"; labelloc=t; node [shape=box, style=rounded, fontname="Helvetica"]; edge [fontname="Helvetica", fontsize=10];
start [shape=circle, style=filled, fillcolor=black, label="", width=0.25]; end [shape=doublecircle, style=filled, fillcolor=black, label="", width=0.2];
d1 [shape=diamond, style="", label="logged in?"]; d2 [shape=diamond, style="", label="own task found?"]; d3 [shape=diamond, style="", label="incomplete?"]; d4 [shape=diamond, style="", label="all new values valid?"];
enter [label="Enter task ID"]; values [label="Enter new values\\n(Enter = keep, - = remove date)"]; apply [label="Apply all changes to a copy"]; save [shape=diamond, style="", label="save succeeded?"]; r5 [label="Show data access error\n(stored data unchanged)"]; ok [label="Show Task updated"];
r1 [label="Show Please log in first"]; r2 [label="Show Not found"]; r3 [label="Show not editable"]; r4 [label="Show validation error\\n(nothing changed)"];
start -> enter -> d1; d1 -> d2 [label="yes"]; d2 -> d3 [label="yes"]; d3 -> values [label="yes"]; values -> d4; d4 -> apply [label="yes"]; apply -> save; save -> ok [label="yes"]; save -> r5 [label="no"]; ok -> end; r5 -> end;
d1 -> r1 [label="no"]; d2 -> r2 [label="no"]; d3 -> r3 [label="no"]; d4 -> r4 [label="no"]; r1 -> end; r2 -> end; r3 -> end; r4 -> end; }'''

COMPONENT = '''digraph Components { rankdir=TB; label="Component diagram"; labelloc=t; node [shape=component, fontname="Helvetica"]; edge [fontname="Helvetica", fontsize=10, arrowhead=vee, style=dashed];
app [label="app (composition root)"]; ui [label="ui (presentation)"]; service [label="service (application)"]; model [label="model (domain)"]; memory [label="repository: in-memory implementations"];
ports [shape=oval, label="UserRepository\\nTodoListRepository"];
app -> ui [label="creates"]; app -> service [label="creates"]; app -> memory [label="creates"]; ui -> service [label="uses"]; ui -> model [label="displays"];
service -> ports [label="requires"]; memory -> ports [label="provides", arrowhead=empty]; service -> model; ports -> model; memory -> model; }'''

DEPLOYMENT = '''digraph Deployment { label="Deployment diagram"; labelloc=t; compound=true; node [shape=box3d, fontname="Helvetica"]; edge [fontname="Helvetica", arrowhead=none];
subgraph cluster_pc { label="<<device>> User computer (Windows / Linux / macOS)";
 term [label="<<executionEnvironment>>\\nTerminal"];
 subgraph cluster_jvm { label="<<executionEnvironment>> Java Virtual Machine 17+"; app [shape=note, label="<<artifact>>\\ncompiled classes (out/)\\nmain class app.Main"]; mem [label="Process memory\\n(all data, lost on exit)"]; } }
term -> app [label="stdin / stdout"]; app -> mem [label="reads / writes"]; }'''

diagrams = [('class-diagram', overview())] + [(f'class-diagram-{k}', view(*v)) for k, v in VIEWS.items()]
diagrams += [('object-diagram', OBJECT), ('activity-diagram', ACTIVITY), ('component-diagram', COMPONENT), ('deployment-diagram', DEPLOYMENT)]
for name, dot in diagrams:
    p = OUT / f'{name}.dot'; p.write_text(dot + '\n', encoding='utf-8')
    subprocess.run(['dot', '-Tpdf', str(p), '-o', str(p.with_suffix('.pdf'))], check=True)

merged = PdfWriter()
for name in ['class-diagram'] + [f'class-diagram-{k}' for k in VIEWS]:
    merged.append(str(OUT / f'{name}.pdf'))
merged.write(str(OUT / 'class-diagram.pdf'))

def sequence():
    c = canvas.Canvas(str(OUT / 'sequence-diagram.pdf'), pagesize=(1150, 1080))
    c.setFont('Helvetica-Bold', 14); c.drawString(30, 1052, 'Sequence diagram: successful task edit (US9)')
    names = [':User', ':CommandLineInterface', ':TaskActions', ':TaskService', ':OwnedLists', ':Session', ':TodoListRepository', 'copy:TodoList', ':Task']
    x = [70 + i * 126 for i in range(len(names))]
    c.setFont('Helvetica', 9)
    for xi, n in zip(x, names):
        c.rect(xi - 55, 1015, 110, 20); c.drawCentredString(xi, 1022, n); c.setDash(3, 3); c.line(xi, 1015, xi, 20); c.setDash()
    U, CLI, TA, TS, OL, SE, RE, TL, TK = range(9)
    find = [(OL, OL, 'all()'), (OL, SE, 'requireUser()'), (SE, OL, '<user>'), (OL, RE, 'findByOwner(ownerId)'), (RE, OL, '<copies of lists>')]
    def lookup():
        return [(TS, OL, 'containing(id)'), (OL, OL, 'all()'), (OL, SE, 'requireUser()'), (SE, OL, '<user>'),
                (OL, RE, 'findByOwner(ownerId)'), (RE, OL, '<copies of lists>'), (OL, TS, '<list>')]
    msgs = [(U, CLI, 'choice "6"'), (CLI, TA, 'commands.get("6").run()'), (TA, U, 'ask task ID'), (U, TA, 'task ID'),
            (TA, TS, 'requireEditableTask(id)')] + lookup() + [(TS, TA, '<task>'), (TA, U, 'show task, ask new values'),
            (U, TA, 'title, priority, date'), (TA, TS, 'editTask(id, title, priority, dueDate)'), (TS, TS, 'requireEditableTask(id)')] + lookup() + [
            (TS, TS, 'parse values, build TaskChanges')] + lookup() + [(TS, TL, 'editTask(taskId, changes, today)'),
            (TL, TK, 'edit(changes, today)'), (TS, RE, 'save(list)'), (TS, TA, '<return>'), (TA, U, '"Task updated."')]
    for i, (a, b, text) in enumerate(msgs):
        y = 995 - i * 23
        reply = text.startswith('<')
        label = f'{i + 1}. {text.strip("<>")}'
        if a == b:
            c.line(x[a], y + 6, x[a] + 25, y + 6); c.line(x[a] + 25, y + 6, x[a] + 25, y - 4); c.line(x[a] + 25, y - 4, x[a], y - 4)
            c.line(x[a], y - 4, x[a] + 6, y - 1); c.line(x[a], y - 4, x[a] + 6, y - 7); c.drawString(x[a] + 30, y - 2, label)
            continue
        d = 1 if b > a else -1
        if reply: c.setDash(4, 2)
        c.line(x[a], y, x[b], y); c.setDash(); c.line(x[b], y, x[b] - 7 * d, y + 3); c.line(x[b], y, x[b] - 7 * d, y - 3)
        c.drawCentredString((x[a] + x[b]) / 2, y + 3, label)
    c.save()
sequence()
print('classes:', len(classes), '| class views:', 1 + len(VIEWS))
