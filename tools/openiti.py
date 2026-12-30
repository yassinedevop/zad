"""Parse OpenITI mARkdown into pages/paragraphs. Text is never rewritten, only unwrapped."""
import re
PAGE = re.compile(r'PageV(\d+)P(\d+)')
MS = re.compile(r'\s*\bms\d+\b')
AR = re.compile(r'[\u0621-\u064a]')

def clean(s):
    s = MS.sub('', s)
    s = re.sub(r'@\w+@?|\(\s*¬?\d+\s*\)|¬', ' ', s)
    s = re.sub(r'\s+', ' ', s).strip()
    return re.sub(r'\s+([.،؛:؟!])', r'\1', s)

def body(path):
    raw = open(path, encoding='utf-8').read()
    raw = raw.split('#META#Header#End#', 1)[-1]
    # unwrap continuation lines
    return re.sub(r'\n~~', ' ', raw).split('\n')

def tokens(path):
    """yield ('p'|'h'|'v'|'pg', value). A page marker closes the page that precedes it."""
    for line in body(path):
        line = line.strip()
        if not line: continue
        kind = 'p'
        if line.startswith('###'):
            kind = 'h'; line = re.sub(r'^###\s*[|$\s]*', '', line)
        else:
            line = re.sub(r'^#\s?', '', line)
        pos = 0
        for m in list(PAGE.finditer(line)) + [None]:
            raw = line[pos:m.start()] if m else line[pos:]
            verse = '%' in raw or bool(re.search(r'\S\s+\.\.\.\s+\S', raw))
            seg = clean(raw.replace(' ... ', ' * ') if verse else raw)
            if AR.search(seg):
                if kind != 'h' and verse: yield 'v', seg
                else: yield kind, seg
            if m:
                yield 'pg', (int(m[1]), int(m[2])); pos = m.end()

def parse(path):
    """-> list of blocks {k, t, v, p, ve, pe}: page where the block starts and ends"""
    pages, cur = [], []
    for k, x in tokens(path):
        if k == 'pg': pages.append((x, cur)); cur = []
        else: cur.append((k, x))
    if cur: pages.append(((pages[-1][0][0], pages[-1][0][1] + 1) if pages else (1, 1), cur))
    text = ' '.join(t for _, bl in pages for _, t in bl)
    punct = len(re.findall(r'[.،؛]', text)) / max(1, len(text)) > .004
    out = []
    if not punct:
        # these files put the paragraph's first line on the heading line: split it back
        for _, bl in pages:
            i = 0
            while i < len(bl) - 1:
                m = re.match(r'(فصل|فائدة جليلة|فائدة|قاعدة جليلة|قاعدة)\s+(.*)', bl[i][1])
                if bl[i][0] == 'h' and m and len(m[2].split()) > 5 and bl[i+1][0] == 'p':
                    bl[i:i+2] = [('h', m[1]), ('p', m[2] + ' ' + bl[i+1][1])]
                i += 1
    for (v, p), bl in pages:
        for i, (k, t) in enumerate(bl):
            last = out[-1] if out else None
            if i == 0 and k == 'p' and last and last['k'] == 'p' and \
               not (punct and re.search(r'[.؟!:"»}\]]\s*$', last['t'])):
                last['t'] += ' ' + t; last['ve'], last['pe'] = v, p
            else: out.append(dict(k=k, t=t, v=v, p=p, ve=v, pe=p))
    return out, punct

def parse_jk_diwan(path):
    """Diwans laid out as '% hemistich % hemistich % n' with 'البحر : x' between poems."""
    raw = open(path, encoding='utf-8').read().split('#META#Header#End#', 1)[-1]
    raw = MS.sub('', re.sub(r'\n~~', ' ', raw))
    out, page = [], 1
    for part in re.split(r'(PageV\d+P\d+|البحر :[^#%\n]*)', raw):
        m = PAGE.match(part)
        if m: page = int(m[2]) + 1; continue
        if part.startswith('البحر'):
            name = clean(re.sub(r'[\d:\-]|البحر', ' ', part)); out.append(dict(k='h', t='من بحر ' + name if name else '• • •', v=1, p=page)); continue
        for line in part.split('\n'):
            if '%' not in line: continue
            h = [clean(re.sub(r'[#\d]', ' ', x)) for x in line.split('%')]
            h = [x for x in h if AR.search(x)]
            if len(h) >= 2: out.append(dict(k='v', t=f'{h[0]} * {h[1]}', v=1, p=page))
    return [dict(b, ve=b['v'], pe=b['p']) for b in out], True
