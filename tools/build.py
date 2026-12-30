#!/usr/bin/env python3
"""Builds web/data from sources/. Fails if any curated quote is not found verbatim."""
import glob, hashlib, json, os, re, shutil, sys
from concurrent.futures import ProcessPoolExecutor
sys.path.insert(0, os.path.dirname(__file__))
from openiti import parse, parse_jk_diwan
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = f'{ROOT}/web/data'
AUTHORS = dict(
 qayyim=('ابن القيم', 'ابن قيم الجوزية', '٦٩١–٧٥١ هـ', 0), rajab=('ابن رجب', 'ابن رجب الحنبلي', '٧٣٦–٧٩٥ هـ', 1),
 jawzi=('ابن الجوزي', 'أبو الفرج ابن الجوزي', 'ت ٥٩٧ هـ', 2), taymiyya=('ابن تيمية', 'شيخ الإسلام ابن تيمية', '٦٦١–٧٢٨ هـ', 3),
 qudama=('ابن قدامة', 'أحمد بن عبد الرحمن بن قدامة المقدسي', 'ت ٦٨٩ هـ', 4), hazm=('ابن حزم', 'ابن حزم الأندلسي', '٣٨٤–٤٥٦ هـ', 5),
 shafii=('الشافعي', 'الإمام الشافعي', '١٥٠–٢٠٤ هـ', 6), atahiya=('أبو العتاهية', 'أبو العتاهية، شاعر الزهد', '١٣٠–٢١١ هـ', 7),
 ilbiri=('الإلبيري', 'أبو إسحاق الإلبيري', 'ت ٤٦٠ هـ', 8))
BOOKS = [ # id, file key, title, author, kind
 ('fawaid','Fawaid','الفوائد','qayyim','نثر'), ('madarij','Madarij','مدارج السالكين','qayyim','نثر'),
 ('wabil','WabilSayyib','الوابل الصيب','qayyim','نثر'), ('dawa','DaWaDawa','الداء والدواء','qayyim','نثر'),
 ('cudda','CuddatSabirin','عدة الصابرين','qayyim','نثر'), ('rawda','RawdatMuhibbin','روضة المحبين','qayyim','نثر'),
 ('tariq','TariqHijratayn','طريق الهجرتين','qayyim','نثر'), ('miftah','MiftahDar','مفتاح دار السعادة','qayyim','نثر'),
 ('nuniyya','KafiyaShafiya','الكافية الشافية (النونية)','qayyim','شعر'),
 ('lataif','LataifMacarif','لطائف المعارف','rajab','نثر'), ('jami','JamicCulum','جامع العلوم والحكم','rajab','نثر'),
 ('rasail','MajmucRasail','مجموع رسائل ابن رجب','rajab','نثر'), ('ikhlas','KalimatIkhsas','كلمة الإخلاص','rajab','نثر'),
 ('takhwif','TakhwifMinNar','التخويف من النار','rajab','نثر'),
 ('sayd','SaydKhatir','صيد الخاطر','jawzi','نثر'), ('mudhish','Mudhish','المدهش','jawzi','نثر'),
 ('bahr','BahrDumuc','بحر الدموع','jawzi','نثر'), ('yaquta','Yaquta','الياقوتة','jawzi','نثر'),
 ('minhaj','MukhtasarMinhaj','مختصر منهاج القاصدين','qudama','نثر'),
 ('ubudiyya','Cubudiyya','العبودية','taymiyya','نثر'), ('zuhd','ZuhdWaWarac','الزهد والورع والعبادة','taymiyya','نثر'),
 ('akhlaq','AkhlaqWaSiyar','الأخلاق والسير','hazm','نثر'),
 ('shafii','0204Shafici','ديوان الإمام الشافعي','shafii','شعر'), ('atahiya','0211Abu','ديوان أبي العتاهية','atahiya','شعر'),
 ('ilbiri','0460Abu','ديوان الإلبيري','ilbiri','شعر')]
# Attribution caveats shown under every post from the book.
NOTES = dict(shafii='كثير من شعر الديوان منسوب إلى الإمام، ولا يثبت كله عنه.', bahr='في نسبة الكتاب إلى ابن الجوزي نظر عند بعض الباحثين.')
# Obvious digitisation slips, corrected by hand. Nothing else in the texts is altered.
ERRATA = dict(shafii=[('إل ه الخلق','إله الخلق'), ('كان عقودك أعظما','كان عفوك أعظما')])
TOPICS = dict(heart='حياة القلب', tawba='التوبة', dhikr='الذكر', dunya='الدنيا', time='الوقت', sabr='الصبر والشكر', love='المحبة',
 night='قيام الليل', death='الموت', desire='الهوى والمعصية', ikhlas='الإخلاص والخلق', ilm='العلم', jannah='الجنة')
AUTO = dict(heart='القلب|القلوب', tawba='التوبة|تائب|تاب', dhikr='الذكر|ذكر الله', dunya='الدنيا', time='الوقت|العمر|أيامك', sabr='الصبر|الشكر|الرضا',
 love='المحبة|الأنس|الشوق', night='الليل|السحر', death='الموت|القبر|القبور', desire='الهوى|المعصية|الذنوب|المعاصي', ikhlas='الإخلاص|الرياء', ilm='العلم')
# Hadith (no room to show grading), chains, polemic and legal debate never enter the feed automatically.
BAD = re.compile('صلى الله عليه|ﷺ|عليه السلام|الحديث|حديث|حدثنا|أخبرنا|مرفوع|خرجه|رواه|وروى|روي|الجهمية|المعتزل|القدرية|الجبرية|الفلاسفة|المتكلم|اختلف|المصنف|الجماع|الوطء|الزن|'
 'الصوفية|التصوف|الفناء|الفقهاء|النحاة|المذهب|قلت|بإسناد|الطلاق|الرافض|النصار|اليهود|الكفار|القول|الوجه|المسألة|المرأة|النساء|العشق|عشاق|هاهنا|تقدم|النبي|الشيخ|الدرجة|البدع|الكفر|الولادة|الولاية|السفر|سيأتي|الآية|الشاعر|الخمر|لواط')
BADSTART = re.compile(r'^(وهذا|فهذا|وهذه|هذا|هذه|وأما|فأما|أما|و?الثاني|و?الثالث|الرابع|الخامس|قوله|وقوله|ومنها|وكذلك|فكذلك|وكذا|ولهذا|فلهذا|وهو|وهي|فهو|فهي|والمقصود|وفي|قالوا|فقال|قال:|ثم |وهؤلاء|أي|يعني|وذلك|و?منهم|كما|فإن|لأن|أنه|أن |وبه|فلما|وله|ولا|فلا|وإن|أحده|بل|إلا|الذي|عن|ومن هنا|فصل|وسبب|ومن اتهام|والمراد|والقصد|وبالجملة|الحاد|السادس|السابع|الثامن|التاسع|العاشر|وشواهد|ويشهد|والثان|وربما|وكان يقول|وعلى كل|وأشار|فانظر|وقد ذكر|ففسر|فبين|فصار|ففي|ونظير|ومعنى|ومن عقوب|وسر|وخدمته|إذا عرفت|واعلم: أن هذه|وعنه|ومن ذلك|وقد كان|وكان بعضهم|وكل ذلك|ولذلك|ولم )')
HEART = re.compile('القلب|القلوب|الذنوب|التوبة|الدنيا|الآخرة|النفس|الذكر|الصبر|الشكر|الموت|العمر|الإخلاص|المحبة|الهوى|الغفلة|البكاء|الليل|الخلوة|ربه|السحر|المعصية|الطاعة|إخواني|الوقت|الهمة|الوعظ')

def h6(t): return hashlib.sha1(t.encode()).hexdigest()[:6]
def tidy(book, t):
    for a, b in ERRATA.get(book, []): t = t.replace(a, b)
    if book == 'sayd':  # editor's footnote numbers glued to words
        t = re.sub(r'(?<=[\u0621-\u064a»"!؟.])\s?\d{1,2}(?=[\s.,،؛:!؟"»)]|$)', '', t); t = re.sub(r'^\d+ ', '', t)
    return t

def load(b):
    bid, key, title, author, kind = b
    path, = glob.glob(f'{ROOT}/sources/*{key}*')
    blocks = (parse_jk_diwan if bid in ('shafii', 'atahiya') else parse)(path)[0]
    for i, x in enumerate(blocks): x['i'] = i; x['h'] = h6(x['t']); x['t'] = tidy(bid, x['t'])
    return bid, blocks

def post(b, x, text, topic, auto=0, end=None):
    e = end or x
    src = dict(id=h6(b + text), b=b, i=x['i'], v=x['v'], p=x['p'], t=topic, x=text)
    if e['pe'] != x['p']: src['pe'] = e['pe']
    if auto: src['a'] = 1
    return src

def span(b, x, a, z):
    t = x['t']; s = t.find(a)
    if s < 0: return None
    e = t.find(z, s)
    return None if e < 0 else t[s:e + len(z)]

def curate(lib):
    out, err = [], []
    for line in open(f'{ROOT}/tools/curated.txt', encoding='utf-8'):
        line = line.strip()
        if not line or line[0] == '#': continue
        b, topic, q = line.split('|', 2); hit = None
        q, _, who = q.partition(' | ')
        for x in lib[b]:
            if q[0] == '#': hit = x['t'] if x['h'] == q[1:] else None
            else: hit = span(b, x, *q.split(' … '))
            if hit: out.append(dict(post(b, x, hit, topic), **({'s': who} if who else {}))); break
        if not hit: err.append(line)
    for poem in re.split(r'\n\s*\n', open(f'{ROOT}/tools/poems.txt', encoding='utf-8').read()):
        lines = [l.strip() for l in poem.split('\n') if l.strip() and l[0] != '#']
        if not lines: continue
        b, topic, title = lines[0].split('|'); vs = []; at = 0
        for l in lines[1:]:
            m = next((x for x in lib[b][at:] if x['k'] == 'v' and x['t'].startswith(l)), None)
            if not m: err.append(f'{title}: {l}'); continue
            if vs and m['i'] - vs[-1]['i'] > 60: err.append(f'{title}: {l} (far away, wrong poem?)')
            at = m['i']; vs.append(m)
        if vs: out.append(dict(post(b, vs[0], '\n'.join(v['t'] for v in vs), topic, end=vs[-1]), k='q', n=title))
    return out, err

def auto(b, blocks, seen, cap):
    c = []
    for x in blocks:
        t = x['t']
        if x['k'] != 'p' or not 70 <= len(t) <= 380 or BAD.search(t) or BADSTART.search(t): continue
        if t[-1] not in '.!؟"»}' or not re.match(r'["«\u0621-\u064a]', t) or re.search(r'[\[\]*()\d]|\.\.', t): continue
        if t.count('"') % 2 or t.count('{') != t.count('}') or t in seen: continue
        s = len(set(HEART.findall(t))) / len(t) ** .4
        topic = max(AUTO, key=lambda k: len(re.findall(AUTO[k], t)))
        if s >= .24 and re.search(AUTO[topic], t): c.append((s, x, topic))
    c.sort(key=lambda z: -z[0])
    return [post(b, x, x['t'], tp, 1) for _, x, tp in c[:cap]]

def dump(p, o):
    os.makedirs(os.path.dirname(p), exist_ok=True)
    json.dump(o, open(p, 'w', encoding='utf-8'), ensure_ascii=False, separators=(',', ':'))

def main():
    with ProcessPoolExecutor(4) as ex: lib = dict(ex.map(load, BOOKS))
    posts, err = curate(lib)
    if err: print('NOT FOUND:', *err, sep='\n  '); sys.exit(1)
    dup = [p['x'][:40] for p in posts if [q['id'] for q in posts].count(p['id']) > 1]
    if dup: print('DUPLICATES', dup); sys.exit(1)
    letters = lambda t: re.sub(r'[^\u0621-\u064a]', '', t)
    seen = {p['x'] for p in posts}; keys = [letters(p['x']) for p in posts]; more = []
    for b in BOOKS:
        for p in auto(b[0], lib[b[0]], seen, 110) if b[4] == 'نثر' else []:
            k = letters(p['x'])
            if any(k[8:48] in o or o[8:48] in k for o in keys): continue  # same saying repeated across books
            keys.append(k); more.append(p)
    if os.path.isdir(OUT): shutil.rmtree(OUT)
    meta = []
    for bid, key, title, author, kind in BOOKS:
        bl = lib[bid]; toc, chunks, cur, size = [], [], [], 0
        for x in bl:
            if x['k'] == 'h' and not (toc and toc[-1][0] == x['t'] == 'فصل'):
                nxt = next((y['t'] for y in bl[x['i']+1:x['i']+2] if y['k'] == 'p'), '')
                name = x['t'].strip('[]').strip()
                if len(name) < 12 and nxt: name += '… ' + ' '.join(nxt.split()[:7])
                toc.append([name[:90], x['i'], x['p'], x['v']])
            if size > 45000: chunks.append(cur); cur, size = [], 0
            cur.append([x['k'], x['t'], x['v'], x['p']]); size += len(x['t'])
        chunks.append(cur); at = 0; starts = []
        for n, c in enumerate(chunks): dump(f'{OUT}/books/{bid}/{n}.json', c); starts.append(at); at += len(c)
        dump(f'{OUT}/books/{bid}/toc.json', toc)
        meta.append(dict(id=bid, t=title, a=author, k=kind, n=len(bl), s=starts, vols=bl[-1]['v'], last=max(x['p'] for x in bl), note=NOTES.get(bid, '')))
    dump(f'{OUT}/index.json', dict(authors={k: dict(s=v[0], n=v[1], d=v[2], c=v[3]) for k, v in AUTHORS.items()}, books=meta, topics=TOPICS))
    dump(f'{OUT}/posts.json', posts); dump(f'{OUT}/more.json', more)
    print(f'{len(posts)} curated ({sum(p.get("k")=="q" for p in posts)} poems), {len(more)} automatic, {len(meta)} books')
if __name__ == '__main__': main()
