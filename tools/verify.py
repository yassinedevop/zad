"""Independent check: every feed quote must appear in the raw source file and on the page it cites.
Compares Arabic letters only and does not use the parser."""
import glob, json, os, re, sys
sys.path.insert(0, os.path.dirname(__file__))
from build import BOOKS, ERRATA, ROOT
L = lambda t: re.sub(r'[^\u0621-\u064a]', '', t)
key = {b[0]: b[1] for b in BOOKS}; raw = {}; bad = []
def pages(b):
    s = open(glob.glob(f'{ROOT}/sources/*{key[b]}*')[0], encoding='utf-8').read().split('#META#Header#End#', 1)[-1]
    parts = re.split(r'PageV(\d+)P(\d+)', re.sub(r'البحر :[^#%]*?(?=\d|\n#|$)', ' ', s)); text, marks = '', []
    for i in range(0, len(parts) - 2, 3): text += L(parts[i]); marks.append((len(text), int(parts[i+1]), int(parts[i+2])))
    text += L(parts[-1]); marks.append((len(text) + 1, 0, 0)); return text, marks
posts = json.load(open(f'{ROOT}/web/data/posts.json')) + json.load(open(f'{ROOT}/web/data/more.json'))
for p in posts:
    b = p['b']; raw.get(b) or raw.update({b: pages(b)}); text, marks = raw[b]
    for line in p['x'].split('\n'):
        for right, wrong in [(y, x) for x, y in ERRATA.get(b, [])]: line = line.replace(right, wrong)
        q, at, on = L(line), -1, []
        while (at := text.find(q, at + 1)) >= 0: on.append(next((v, n) for e, v, n in marks if at < e))
        if not on: bad.append((p['id'], b, 'missing', line[:50]))
        elif p.get('k') != 'q' and not any(v == p['v'] and p['p'] <= n <= p.get('pe', p['p']) for v, n in on): bad.append((p['id'], b, 'page', p['p'], on))
print(f'{len(posts)} posts checked, {len(bad)} problems'); print(*bad[:20], sep='\n'); sys.exit(bool(bad))
