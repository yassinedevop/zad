'use strict';
/* زاد — everything stays on this device: no account, no server, no tracking. */
const $ = (s, r = document) => r.querySelector(s), $$ = (s, r = document) => [...r.querySelectorAll(s)];
const esc = s => String(s).replace(/[&<>"']/g, c => `&#${c.charCodeAt(0)};`);
const num = n => Number(n).toLocaleString('ar-EG', { useGrouping: false });
const KEY = 'zad-v1';
const S = Object.assign({ likes: {}, saves: {}, notes: {}, seen: {}, w: {}, days: {}, place: {}, stories: {}, auto: true, rf: 22, journal: [] },
  (() => { try { return JSON.parse(localStorage.getItem(KEY)) || {}; } catch { return {}; } })());
let saveT; const flush = () => { clearTimeout(saveT); saveT = 0; try { localStorage.setItem(KEY, JSON.stringify(S)); } catch { toast('تعذر الحفظ على هذا الجهاز'); } };
const save = () => { if (!saveT) saveT = setTimeout(flush, 400); };
addEventListener('pagehide', flush);
document.addEventListener('visibilitychange', () => document.hidden && saveT && flush());

const day = (d = new Date()) => `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
const today = () => S.days[day()] ||= { r: 0, d: 0 };
const ago = n => { const d = new Date(); d.setDate(d.getDate() - n); return day(d); };
function streak() { let n = 0, i = S.days[day()]?.r ? 0 : 1; while (S.days[ago(i)]?.r) { n++; i++; } return n; }

const I = {
  home: '<path d="M3 11 12 3l9 8v10h-6v-6H9v6H3z"/>', search: '<circle cx="11" cy="11" r="7"/><path d="m16.5 16.5 5 5"/>',
  reel: '<rect x="3" y="3" width="18" height="18" rx="5"/><path d="m10 8.5 6 3.5-6 3.5z"/>', book: '<path d="M12 6c-3-2-6-2-9-1.500v14c3-.5 6-.5 9 1.500 3-2 6-2 9-1.500v-14C18 4 15 4 12 6zm0 0v14"/>',
  me: '<circle cx="12" cy="8" r="4.500"/><path d="M3.500 21c1-5 4.500-7 8.500-7s7.500 2 8.500 7"/>', heart: '<path d="M12 20.500C5 15.500 2.500 12 2.500 8.500A5 5 0 0 1 12 6.300a5 5 0 0 1 9.500 2.200c0 3.500-2.500 7-9.500 12z"/>',
  pen: '<path d="M4 20l1-5L16 4l4 4L9 19zM14 6l4 4"/>', share: '<path d="M12 15V3m-5 5 5-5 5 5M5 13v8h14v-8"/>', save: '<path d="M6 3h12v18l-6-5-6 5z"/>',
  dots: '<circle cx="5" cy="12" r="1"/><circle cx="12" cy="12" r="1"/><circle cx="19" cy="12" r="1"/>', x: '<path d="M5 5l14 14M19 5 5 19"/>', back: '<path d="m9 5 7 7-7 7"/>',
  list: '<path d="M4 6h16M4 12h16M4 18h16"/>', sun: '<circle cx="12" cy="12" r="4.500"/><path d="M12 2v2.500M12 19.500V22M2 12h2.500M19.500 12H22M5 5l1.700 1.700M17.300 17.300 19 19M19 5l-1.700 1.700M6.700 17.300 5 19"/>' };
const icon = n => `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.800" stroke-linejoin="round" stroke-linecap="round" aria-hidden="true">${I[n]}</svg>`;
const ico = (n, label, cls = '') => `<button class="ico ${cls}" data-do="${n}" aria-label="${label}">${icon(n)}</button>`;

// ground, text, highlight. Drawn from tilework, bindings and manuscript illumination.
const INK = [['#0e4d45', '#fff', '#f3cf7a'], ['#1d3a6e', '#fff', '#a9d4ff'], ['#7a2435', '#fff', '#ffc9a8'], ['#e9dcc0', '#2a2013', '#8a3a1c'], ['#38285c', '#fff', '#f0c1e0'], ['#a8501f', '#fff', '#ffe3a3'], ['#16211e', '#fff', '#7fd6b4'], ['#c9dcd3', '#12302a', '#8a2f3f'], ['#1b5a72', '#fff', '#ffd9a0']];
const AV = ['#0e4d45', '#1d3a6e', '#7a2435', '#38285c', '#8a5a14', '#1b5a72', '#a8501f', '#4d5b2a', '#8a2f5a'];
const hash = s => { let h = 7; for (const c of s) h = (h * 31 + c.charCodeAt(0)) >>> 0; return h; };
const ink = p => INK[hash(p.id) % INK.length];
const style = p => { const [c, f, g] = ink(p); return `--c:${c};--f:${f};--g:${g}`; };
const PATS = [ // eight-point star, hexagon weave, interlaced squares
  [80, '<path d="M40 8 49.400 17.400H62.600V30.600L72 40 62.600 49.400V62.600H49.400L40 72 30.600 62.600H17.400V49.400L8 40 17.400 30.600V17.400H30.600zM0 40h8M72 40h8M40 0v8M40 72v8"/>'],
  [60, '<path d="M30 4 52.500 17v26L30 56 7.500 43V17zM30 4v52M7.500 17l45 26M52.500 17l-45 26M0 30h7.500M52.500 30H60"/>'],
  [72, '<path d="M36 6 66 36 36 66 6 36zM15 15h42v42H15zM0 0l15 15M72 0 57 15M0 72l15-15M72 72 57 57"/>']];
let pid_ = 0; const pat = p => { const k = hash(p.id) % 3, id = 'k' + ++pid_; return `<svg class="pat" width="100%" height="100%" aria-hidden="true"><defs><pattern id="${id}" width="${PATS[k][0]}" height="${PATS[k][0]}" patternUnits="userSpaceOnUse"><g fill="none" stroke="currentColor" stroke-width="1.500">${PATS[k][1]}</g></pattern></defs><rect width="100%" height="100%" fill="url(#${id})"/></svg>`; };

let IX, P = [], BY = {}, BOOK = {};
const author = p => IX.authors[BOOK[p.b].a];
const avatar = a => `<span class="av" style="--c:${AV[IX.authors[a].c]}">${esc(IX.authors[a].s.replace(/^(ابن|أبو|ال) ?/, '').replace(/^ال/, '').slice(0, 1))}</span>`;
const ref = p => `${BOOK[p.b].t}، ${BOOK[p.b].vols > 1 ? `ج ${num(p.v)}، ` : ''}ص ${num(p.p)}${p.pe ? `–${num(p.pe)}` : ''}`;
const aya = t => esc(t).replace(/\{([^{}]+)\}/g, '<span class="aya">﴿$1﴾</span>');
const verse = l => `<div class="verse">${l.split(' * ').map(h => `<span>${esc(h)}</span>`).join('')}</div>`;
const size = n => n < 70 ? 33 : n < 130 ? 28 : n < 210 ? 24 : n < 330 ? 21 : 19;
function card(p, mode) {
  if (p.k === 'q') {
    const v = p.x.split('\n'), per = mode === 'one' ? 5 : 3, out = [];
    if (mode === 'one') return `<div class="card" style="${style(p)}">${pat(p)}<div>${v.slice(0, per).map(verse).join('')}</div></div>`;
    for (let i = 0; i < v.length; i += per) out.push(v.slice(i, i + per));
    if (out.length > 1 && out.at(-1).length === 1) out.at(-1).unshift(out.at(-2).pop());
    const many = out.length > 1;
    return `<div class="slides" tabindex="0" aria-label="${esc(p.n)}">${out.map(s => `<div class="card" style="${style(p)}">${pat(p)}<div>${s.map(verse).join('')}</div></div>`).join('')}</div>${many ? `<div class="dots">${out.map((_, i) => `<i class="${i ? '' : 'on'}"></i>`).join('')}</div>` : ''}`;
  }
  const n = p.x.length;
  return `<div class="card ${n > 330 && !mode ? 'long' : ''}" style="${style(p)};--fs:${mode && n > 420 ? 17 : size(n)}px">${pat(p)}<p>${aya(p.x)}${p.s ? `<span class="who">${esc(p.s)}</span>` : ''}</p></div>`;
}
const head = (p, btn = ico('dots', 'خيارات')) => { const a = BOOK[p.b].a; return `<div class="ph"><a href="#/author/${a}">${avatar(a)}<span><b>${esc(IX.authors[a].s)}</b><small>${esc(p.k === 'q' ? p.n : BOOK[p.b].t)}</small></span></a><span class="grow"></span>${btn}</div>`; };
const acts = p => ico('heart', 'أعجبني', 'like' + (S.likes[p.id] ? ' on' : '')) + ico('pen', 'اكتب خاطرة') + ico('share', 'مشاركة صورة');
const keep = p => ico('save', 'حفظ', S.saves[p.id] ? 'on' : '');
const cap = p => `<div class="cap"><a href="#/book/${p.b}/${p.i}/${p.id}">${esc(ref(p))} · اقرأ في الكتاب</a> <button class="tag" data-topic="${p.t}">#${esc(IX.topics[p.t].replace(/ /g, '_'))}</button>${p.a ? '<p>مقتطف اختاره البرنامج آليا، فاقرأه في سياقه.</p>' : ''}${BOOK[p.b].note ? `<p>${esc(BOOK[p.b].note)}</p>` : ''}${S.notes[p.id] ? `<div class="note">${esc(S.notes[p.id])}</div>` : ''}</div>`;
const post = p => `<article class="post" data-id="${p.id}">${head(p)}${card(p)}<div class="acts">${acts(p)}<span class="grow"></span>${keep(p)}</div>${cap(p)}</article>`;

/* ---------- choosing what comes next ---------- */
const weight = p => (S.w['t:' + p.t] ?? 1) * (S.w['a:' + BOOK[p.b].a] ?? 1);
const nudge = (p, by) => { for (const k of ['t:' + p.t, 'a:' + BOOK[p.b].a]) S.w[k] = Math.min(4, Math.max(.15, (S.w[k] ?? 1) + by)); save(); };
function deck(max = 1e9) { // endless: unseen first, then the longest unseen come back
  const used = new Set(), tail = [];
  return n => {
    const out = [];
    while (out.length < n) {
      let pool = P.filter(p => !used.has(p.id) && p.x.length <= max && (!p.a || (S.auto && tail.length > 5)));
      if (!pool.length) { used.clear(); tail.forEach(p => used.add(p.id)); continue; }
      const now = Date.now(), last = tail.at(-1), prev = tail.at(-2);
      let best, top = -1;
      for (const p of pool) {
        const s = S.seen[p.id], fresh = s ? Math.min(.25, (now - s) / 864e5 / 120) + .005 : 1;
        let v = weight(p) * fresh * (p.a ? .12 : p.k === 'q' ? 1.6 : 1) * -1 / Math.log(Math.random());
        if (last) { if (BOOK[p.b].a === BOOK[last.b].a) v *= prev && BOOK[prev.b].a === BOOK[p.b].a ? .02 : .3; if (p.t === last.t) v *= .3; if (p.k && last.k) v *= .05; if (ink(p) === ink(last)) v *= .1; }
        if (v > top) { top = v; best = p; }
      }
      used.add(best.id); tail.push(best); if (tail.length > 12) tail.shift(); out.push(best);
    }
    return out;
  };
}

/* ---------- pauses inside the scroll ---------- */
const DHIKR = [['أستغفر الله وأتوب إليه', 33], ['سبحان الله وبحمده', 33], ['لا إله إلا الله', 33], ['الحمد لله', 33], ['اللهم صل على محمد', 10]];
const ASK = ['أي ذنب تنوي أن تتركه من اليوم؟', 'ما النعمة التي نسيت شكرها هذا الأسبوع؟', 'ما العمل الصغير الذي تستطيع أن تداوم عليه؟', 'من الذي يحتاج منك إلى اعتذار أو دعاء؟', 'أين ضاع وقتك أمس؟'];
let pauses = Math.floor(Math.random() * 10);
function pause() {
  const k = pauses++;
  if (k % 3 === 2) { const q = ASK[(k / 3 | 0) % ASK.length]; return `<div class="do" data-ask="${esc(q)}"><h3>${esc(q)}</h3><p>يبقى الجواب على جهازك وحدك.</p><textarea aria-label="${esc(q)}"></textarea><button class="btn go" data-do="journal">احفظ</button></div>`; }
  const [t, n] = DHIKR[k % DHIKR.length];
  return `<div class="do"><h3>قبل أن تكمل</h3><p>اضغط مع كل ذكرة، بقلب حاضر.</p><button class="tap" data-do="tap" data-n="${n}" data-c="0">${esc(t)}<small>${num(n)}</small></button></div>`;
}

/* ---------- views ---------- */
const next = deck(); let made = 0, dwell = new Map();
const looker = new IntersectionObserver(es => { for (const e of es) {
  const id = e.target.dataset.id;
  if (e.isIntersecting) dwell.set(e.target, Date.now());
  else if (dwell.has(e.target)) { const ms = Date.now() - dwell.get(e.target); dwell.delete(e.target); if (ms > 9000) nudge(BY[id], .05); continue; } else continue;
  setTimeout(() => { if (!dwell.has(e.target)) return; if (!e.target.dataset.r) { e.target.dataset.r = 1; S.seen[id] = Date.now(); today().r++; save(); bar(); } }, 1500);
} }, { threshold: .55 });
function watch(root) { $$('[data-id]:not([data-w])', root).forEach(e => { e.dataset.w = 1; looker.observe(e); }); $$('.slides:not([data-w])', root).forEach(s => { s.dataset.w = 1; s.addEventListener('scroll', () => { const i = Math.round(Math.abs(s.scrollLeft) / s.clientWidth); $$('i', s.nextElementSibling?.matches('.dots') ? s.nextElementSibling : document.createElement('i')).forEach((d, j) => d.classList.toggle('on', i === j)); }, { passive: true }); }); }
function more() { let h = ''; for (const p of next(6)) { h += post(p); if (++made % 8 === 0) h += pause(); } const f = $('#posts'); f.insertAdjacentHTML('beforeend', h); watch(f); }
new IntersectionObserver(e => { if (e[0].isIntersecting && IX) { more(); } }, { rootMargin: '1800px' }).observe($('.sentinel'));
addEventListener('scroll', () => { if (view === 'feed' && IX && innerHeight + scrollY > document.documentElement.scrollHeight - 2000) more(); if (view === 'reader') readScroll(); }, { passive: true });

function bar() { const n = streak(); $('#streak').innerHTML = n ? icon('sun') + num(n) : ''; }
function stories() {
  $('#stories').innerHTML = Object.keys(IX.authors).filter(a => P.some(p => !p.a && BOOK[p.b].a === a)).map(a => [S.stories[a] === day(), a]).sort((x, y) => x[0] - y[0])
    .map(([seen, a]) => `<button class="st ${seen ? 'seen' : ''}" data-story="${a}"><span class="ring">${avatar(a)}</span><b>${esc(IX.authors[a].s)}</b></button>`).join('');
}
let ST = null;
function openStory(a) {
  const d = new Date(), seed = hash(a + day(d)); // the same handful all day, new ones tomorrow
  const list = P.filter(p => !p.a && BOOK[p.b].a === a && p.x.length < 420).sort((x, y) => (hash(x.id) ^ seed) - (hash(y.id) ^ seed)).slice(0, 5);
  ST = { a, list, i: 0 }; $('#story').hidden = false; document.body.style.overflow = 'hidden'; drawStory();
}
function drawStory() {
  clearTimeout(ST.t); const p = ST.list[ST.i], ms = 5000 + p.x.length * 45, el = $('#story');
  el.style.cssText = `--c:${ink(p)[0]};--d:${ms}ms`; el.classList.remove('held');
  el.innerHTML = `<div class="segs">${ST.list.map((_, i) => `<i class="${i < ST.i ? 'done' : i === ST.i ? 'now' : ''}"></i>`).join('')}</div>${head(p, ico('x', 'إغلاق'))}${card(p, 'one')}<div class="foot"><a href="#/book/${p.b}/${p.i}/${p.id}">${esc(ref(p))}</a></div>`;
  if (ink(p)[1] !== '#fff') $$('.ph,.foot,.ph small', el).forEach(x => x.style.color = ink(p)[1]);
  S.seen[p.id] = Date.now(); today().r++; bar(); save(); ST.end = Date.now() + ms; ST.t = setTimeout(() => step(1), ms);
}
function step(d) {
  if (!ST) return; const i = ST.i + d;
  if (i < 0) return drawStory();
  if (i < ST.list.length) { ST.i = i; return drawStory(); }
  S.stories[ST.a] = day(); save();
  const order = $$('.st').map(b => b.dataset.story), nx = order[order.indexOf(ST.a) + 1];
  if (nx && S.stories[nx] !== day()) openStory(nx); else closeStory();
}
function closeStory() { if (!ST) return; clearTimeout(ST.t); ST = null; $('#story').hidden = true; $('#story').innerHTML = ''; document.body.style.overflow = ''; stories(); }
{ const el = $('#story'); let down = 0, left = 0;
  el.addEventListener('pointerdown', e => { if (!ST || e.target.closest('button,a')) return; down = Date.now(); left = ST.end - down; clearTimeout(ST.t); el.classList.add('held'); });
  const up = e => { if (!down || !ST) return; const held = Date.now() - down; down = 0; el.classList.remove('held');
    if (held < 260 && e.type === 'pointerup') { const r = el.getBoundingClientRect(); step(e.clientX - r.left < r.width * .67 ? 1 : -1); } else { ST.end = Date.now() + left; ST.t = setTimeout(() => step(1), left); } };
  el.addEventListener('pointerup', up); el.addEventListener('pointercancel', up); }

const strip = s => s.replace(/[\u064b-\u0652\u0640]/g, '').replace(/[أإآ]/g, 'ا').replace(/ى/g, 'ي').replace(/ة/g, 'ه');
const tile = p => `<button data-open="${p.id}" style="${style(p)}"><span>${p.k === 'q' ? esc(p.n) : aya(p.x.slice(0, 170))}</span></button>`;
let XT = '', gridOrder;
function explore() {
  const v = $('#v-explore');
  if (!v.innerHTML) v.innerHTML = `<div class="pad" style="padding-bottom:0"><input type="search" id="q" placeholder="ابحث في الأقوال والقصائد" aria-label="بحث"></div><div class="chips"></div><div class="grid mix"></div>`;
  $('.chips', v).innerHTML = [['', 'الكل'], ['poem', 'قصائد'], ...Object.entries(IX.topics)].map(([k, t]) => `<button data-chip="${k}" aria-pressed="${XT === k}">${esc(t)}</button>`).join('');
  const q = strip($('#q').value.trim()); gridOrder ||= new Map(P.map(p => [p.id, Math.random() + (p.a ? 1 : 0)]));
  const r = P.filter(p => (XT === 'poem' ? p.k : !XT || p.t === XT) && (S.auto || !p.a) && (!q || strip(p.x + ' ' + (p.n || '') + ' ' + BOOK[p.b].t + ' ' + author(p).n).includes(q))).sort((a, b) => gridOrder.get(a.id) - gridOrder.get(b.id));
  $('.grid', v).innerHTML = r.slice(0, 240).map(tile).join(''); $('.empty', v)?.remove();
  if (!r.length) v.insertAdjacentHTML('beforeend', '<p class="empty">لم نجد شيئا. جرب كلمة واحدة، مثل: الصبر.</p>');
}
let reelNext;
function reels() {
  const v = $('#v-reels');
  const add = n => { v.insertAdjacentHTML('beforeend', reelNext(n).map(p => { const f = ink(p)[1]; return `<div class="reel" data-id="${p.id}" style="${style(p)}">${card(p, 'one')}<div class="side" style="color:${f}">${ico('heart', 'أعجبني', 'like' + (S.likes[p.id] ? ' on' : ''))}${ico('pen', 'اكتب خاطرة')}${ico('share', 'مشاركة صورة')}${keep(p)}</div><div class="cap" style="color:${f}">${head(p, '').replace('<small>', `<small style="color:inherit">`)}<a style="color:inherit" href="#/book/${p.b}/${p.i}/${p.id}">${esc(ref(p))} · اقرأ في الكتاب</a></div></div>`; }).join('')); watch(v); };
  if (!reelNext) { reelNext = deck(500); add(6); v.addEventListener('scroll', () => { if (v.scrollTop + v.clientHeight * 4 > v.scrollHeight) add(6); }, { passive: true }); }
}
const cover = b => `<span class="bk" style="--c:${AV[(IX.books.indexOf(b) * 4) % 9]}">${esc(b.t)}</span>`;
const pct = b => Math.round(100 * (S.place[b.id]?.i || 0) / Math.max(1, b.n - 1));
function books() {
  const cur = IX.books.filter(b => S.place[b.id]).sort((a, b) => S.place[b.id].at - S.place[a.id].at)[0];
  const sh = k => IX.books.filter(b => b.k === k).map(b => `<a href="#/book/${b.id}">${cover(b)}<small>${esc(IX.authors[b.a].s)}${S.place[b.id] ? ` · ${num(pct(b))}٪` : ''}</small></a>`).join('');
  $('#v-books').innerHTML = `<div class="pad"><h1>المكتبة</h1>${cur ? `<a class="go-on" href="#/book/${cur.id}">${cover(cur)}<span><b>أكمل ${esc(cur.t)}</b><br><small class="dim">وقفت عند ص ${num(S.place[cur.id].p)}</small></span></a>` : ''}<h2>كتب القلوب</h2><div class="shelf">${sh('نثر')}</div><h2>الدواوين والقصائد</h2><div class="shelf">${sh('شعر')}</div></div>`;
}
/* reader */
let R = null;
const get = async u => { const r = await fetch(u); if (!r.ok) throw Error(u); return r.json(); };
const chunkOf = (b, i) => { let n = 0; while (n + 1 < b.s.length && b.s[n + 1] <= i) n++; return n; };
async function reader(id, at, pid) {
  const b = BOOK[id]; if (!b) return go('#/books');
  const i = at != null && at !== '' ? Math.min(+at || 0, b.n - 1) : S.place[id]?.i || 0, v = $('#v-reader');
  const me = R = { b, i, lo: 0, hi: -1, busy: true, pid };
  v.innerHTML = `<div class="rbar">${ico('back', 'رجوع')}<b>${esc(b.t)}<small id="where"></small></b><button class="ico" data-do="smaller" aria-label="تصغير الخط">ا−</button><button class="ico" data-do="bigger" aria-label="تكبير الخط">ا+</button>${ico('list', 'الفهرس')}<i id="prog"></i></div><div class="text" style="--rf:${S.rf}px"><p class="empty">يفتح الكتاب…</p></div>`;
  try {
    const n = chunkOf(b, i), d = await get(`data/books/${id}/${n}.json`); if (R !== me) return;
    $('.text', v).innerHTML = blocks(d, b.s[n]); me.lo = me.hi = n; me.busy = false;
    if (n > 0) $('.text', v).insertAdjacentHTML('afterbegin', '<button class="btn" data-do="up" style="display:block;margin:8px auto">ما قبله</button>');
    await document.fonts.ready; if (R !== me) return; const el = (pid && $('mark', v)) || $(`[data-i="${i}"]`, v); if (i && el) el.scrollIntoView({ block: pid ? 'center' : 'start' }); else scrollTo(0, 0); if (i && !pid) scrollBy(0, -70);
    readScroll();
  } catch { $('.text', v).innerHTML = '<p class="empty">تعذر فتح الكتاب. تأكد من الاتصال ثم أعد المحاولة.</p>'; }
}
function blocks(d, from) {
  let pg = '', p = BY[R.pid];
  return d.map(([k, t, vol, page], j) => {
    const i = from + j, mark = pg !== '' && pg !== vol + '/' + page ? `<div class="pg">${R.b.vols > 1 ? `ج ${num(vol)} · ` : ''}ص ${num(page)}</div>` : ''; pg = vol + '/' + page;
    let h = k === 'h' ? esc(t) : k === 'v' ? t.split(' * ').map(x => `<span>${esc(x)}</span>`).join('') : aya(t);
    if (p && p.b === R.b.id) { if (k === 'v' && p.k && p.x.split('\n').includes(t)) h = t.split(' * ').map(x => `<span><mark>${esc(x)}</mark></span>`).join(''); else if (i === p.i && t.includes(p.x)) h = aya(t).replace(aya(p.x), m => `<mark>${m}</mark>`); }
    return mark + (k === 'h' ? `<h2 data-i="${i}" data-p="${page}">${h}</h2>` : `<${k === 'v' ? 'div class="bayt"' : 'p'} data-i="${i}" data-p="${page}">${h}</${k === 'v' ? 'div' : 'p'}>`);
  }).join('');
}
let rT = 0;
function readScroll() {
  if (!R || R.busy || Date.now() - rT < 120) return; rT = Date.now();
  if (innerHeight + scrollY > document.documentElement.scrollHeight - 2500 && R.hi + 1 < R.b.s.length) { const me = R; me.busy = true; get(`data/books/${R.b.id}/${R.hi + 1}.json`).then(d => { if (R !== me) return; me.hi++; $('#v-reader .text').insertAdjacentHTML('beforeend', blocks(d, me.b.s[me.hi])); }).catch(() => toast('انقطع الاتصال')).finally(() => setTimeout(() => me.busy = false, 300)); }
  const el = document.elementsFromPoint(innerWidth / 2, 130).map(e => e.closest?.('[data-i]')).find(Boolean); if (!el) return;
  const i = +el.dataset.i; S.place[R.b.id] = { i, p: +el.dataset.p, at: Date.now() }; if (R.cur !== i) { R.cur = i; if (++R.n % 5 === 0 || !today().r) { today().r++; bar(); } } save();
  $('#where').textContent = `ص ${num(el.dataset.p)} من ${num(R.b.last)} · ${num(pct(R.b))}٪`; $('#prog').style.width = pct(R.b) + '%';
}
function me() {
  const saved = Object.keys(S.saves).filter(i => BY[i]).sort((a, b) => S.saves[b] - S.saves[a]).map(i => BY[i]), liked = Object.keys(S.likes).filter(i => BY[i]).sort((a, b) => S.likes[b] - S.likes[a]).map(i => BY[i]), noted = Object.keys(S.notes).filter(i => BY[i]);
  const w = Object.entries(IX.topics).map(([k, t]) => [t, S.w['t:' + k] ?? 1]).sort((a, b) => b[1] - a[1]).slice(0, 6), t = today();
  const grid = (a, e) => a.length ? `<div class="grid" style="margin-inline:-16px">${a.map(tile).join('')}</div>` : `<p class="dim">${e}</p>`;
  $('#v-me').innerHTML = `<div class="pad"><h1>زادك</h1>
  <div class="stats"><span><b>${num(streak())}</b>أيام متصلة</span><span><b>${num(t.r)}</b>قراءات اليوم</span><span><b>${num(t.d)}</b>أذكار اليوم</span></div>
  <div class="week">${[6, 5, 4, 3, 2, 1, 0].map(n => { const d = new Date(); d.setDate(d.getDate() - n); return `<span><i class="${S.days[ago(n)]?.r ? 'on' : ''}"></i>${d.toLocaleDateString('ar', { weekday: 'short' })}</span>`; }).join('')}</div>
  <h2>المحفوظات</h2>${grid(saved, 'اضغط علامة الحفظ تحت أي قول لتجده هنا.')}
  <h2>ما أحببت</h2>${grid(liked, 'اضغط مرتين على أي بطاقة أعجبتك.')}
  <h2>خواطرك</h2>${noted.map(i => `<button class="row" data-open="${i}"><span>${esc(S.notes[i])}<small>على: ${esc(BY[i].x.slice(0, 60))}…</small></span></button>`).join('')}${S.journal.slice(-20).reverse().map(j => `<div class="row"><span>${esc(j.a)}<small>${esc(j.q)}</small></span></div>`).join('') || (noted.length ? '' : '<p class="dim">ما تكتبه يبقى على جهازك.</p>')}
  <h2>ما يميل إليه قلبك</h2>${w.map(([t, x]) => `<div class="row"><span>${esc(t)}</span><div class="bar"><i style="width:${x / 4 * 100}%"></i></div></div>`).join('')}<p class="dim">يتعلم الترتيب من إعجابك وحفظك وطول وقوفك، ولا يخرج شيء من جهازك.</p>
  <h2>الإعدادات</h2>
  <label class="row"><span>أظهر المقتطفات الآلية<small>فقرات من الكتب لم تراجع واحدة واحدة</small></span><input type="checkbox" id="auto" ${S.auto ? 'checked' : ''}></label>
  <button class="row" data-do="offline"><span>حمل المكتبة للقراءة بلا إنترنت<small id="off">نحو ٢٣ ميغابايت</small></span></button>
  <button class="row" data-do="export"><span>نسخة احتياطية<small>محفوظاتك وخواطرك في ملف</small></span></button>
  <button class="row" data-do="import"><span>استرجاع نسخة</span></button>
  <p class="dim" style="font-size:13px">نصوص الكتب من مدونة OpenITI (رخصة CC BY-NC-SA 4.0). النص رقمي وقد تقع فيه أخطاء نسخ، فارجع إلى المطبوع عند النقل. والأحاديث المذكورة داخل الكتب لم تخرج هنا.</p></div>`;
}

/* ---------- actions ---------- */
let tT; function toast(t) { const e = $('#toast'); e.textContent = t; e.classList.add('on'); clearTimeout(tT); tT = setTimeout(() => e.classList.remove('on'), 1800); }
function sheet(h) { $('#sheet').innerHTML = `<div role="dialog" aria-modal="true">${h}</div>`; $('#sheet').hidden = false; document.body.style.overflow = 'hidden'; }
function closeSheet() { $('#sheet').hidden = true; if (!ST) document.body.style.overflow = ''; }
const paint = id => $$(`[data-id="${id}"]`).forEach(e => { $$('[data-do=heart]', e).forEach(b => b.classList.toggle('on', !!S.likes[id])); $$('[data-do=save]', e).forEach(b => b.classList.toggle('on', !!S.saves[id])); });
function like(p, only) { if (S.likes[p.id]) { if (only) return; delete S.likes[p.id]; nudge(p, -.25); } else { S.likes[p.id] = Date.now(); nudge(p, .25); navigator.vibrate?.(12); } paint(p.id); save(); }
function openPost(id) { const p = BY[id]; sheet(`<div data-id="${id}" data-w="1" style="margin:-18px -18px 0">${post(p).replace('content-visibility', '')}</div>`); watch($('#sheet')); }
function noteSheet(p) { sheet(`<h2>خاطرة</h2><p class="dim">${esc(p.x.slice(0, 90))}…</p><textarea id="nt" aria-label="خاطرتك" placeholder="ماذا أيقظ فيك هذا الكلام؟">${esc(S.notes[p.id] || '')}</textarea><p><button class="btn go" data-do="notesave" data-pid="${p.id}">احفظ</button></p>`); $('#nt').focus(); }
async function shareImg(p) {
  await Promise.all([document.fonts.load('60px Amiri', 'قلب'), document.fonts.load('30px Plex', 'قلب')]);
  const W = 1080, H = 1350, c = Object.assign(document.createElement('canvas'), { width: W, height: H }), x = c.getContext('2d'), [bg, fg, hi] = ink(p);
  x.fillStyle = bg; x.fillRect(0, 0, W, H); x.direction = 'rtl'; x.textAlign = 'center';
  const [ps, d] = PATS[hash(p.id) % 3], path = new Path2D(d.match(/d="([^"]+)"/)[1]);
  x.strokeStyle = fg; x.globalAlpha = .1; x.lineWidth = 1; for (let i = 0; i < W; i += ps * 2) for (let j = 0; j < H; j += ps * 2) { x.save(); x.translate(i, j); x.scale(2, 2); x.stroke(path); x.restore(); } x.globalAlpha = 1;
  const poem = p.k === 'q', src = poem ? p.x.split('\n').slice(0, 6).flatMap(l => l.split(' * ')) : [p.x.replace(/\{([^{}]+)\}/g, '﴿$1﴾')];
  let fs = 76, lines; do { fs -= 4; x.font = `${fs}px Amiri`; lines = []; for (const s of src) { let l = ''; for (const w of s.split(' ')) { const t = l ? l + ' ' + w : w; if (x.measureText(t).width > W - 180 && l) { lines.push([l, s]); l = w; } else l = t; } lines.push([l, s]); } } while (lines.length * fs * 1.8 > H - 380 && fs > 26);
  let y = (H - 130 - lines.length * fs * 1.8) / 2 + fs * 1.2; for (const [l, s] of lines) { x.fillStyle = poem && src.indexOf(s) % 2 ? hi : fg; x.fillText(l, W / 2, y); y += fs * 1.8; }
  x.fillStyle = hi; x.font = '600 34px Plex'; x.fillText((p.s ? p.s + '، نقله ' : '') + author(p).s, W / 2, H - 130); x.fillStyle = fg; x.font = '28px Plex'; x.fillText(ref(p), W / 2, H - 80);
  const blob = await new Promise(r => c.toBlob(r, 'image/png')), file = new File([blob], `zad-${p.id}.png`, { type: 'image/png' });
  if (navigator.canShare?.({ files: [file] })) { try { await navigator.share({ files: [file] }); return; } catch (e) { if (e.name === 'AbortError') return; } }
  download(blob, file.name); toast('حفظت الصورة');
}
function download(blob, name) { const a = document.createElement('a'); a.href = URL.createObjectURL(blob); a.download = name; a.click(); setTimeout(() => URL.revokeObjectURL(a.href), 5000); }
const DO = {
  heart: p => like(p), save: p => { if (S.saves[p.id]) delete S.saves[p.id]; else { S.saves[p.id] = Date.now(); nudge(p, .4); toast('حفظ في زادك'); } paint(p.id); save(); },
  pen: noteSheet, share: p => shareImg(p).catch(() => toast('تعذر إنشاء الصورة')),
  dots: p => sheet(`<h2>${esc(ref(p))}</h2><button class="row" data-do="copy" data-pid="${p.id}"><span>انسخ النص مع المصدر</span></button><button class="row" data-do="less" data-pid="${p.id}"><span>أظهر أقل من هذا<small>${esc(IX.topics[p.t])}، ${esc(author(p).s)}</small></span></button>`),
  copy: async p => { try { await navigator.clipboard.writeText(`${p.x.replace(/ \* /g, ' … ')}\n${p.s ? p.s + '، نقله ' : ''}${author(p).s}، ${ref(p)}`); toast('نسخ'); } catch { toast('تعذر النسخ'); } closeSheet(); },
  less: p => { nudge(p, -.4); closeSheet(); toast('سيقل ظهوره'); },
  notesave: p => { const t = $('#nt').value.trim(); if (t) S.notes[p.id] = t; else delete S.notes[p.id]; save(); closeSheet(); toast('حفظت الخاطرة'); $$(`.post[data-id="${p.id}"]`).forEach(e => $('.cap', e).outerHTML = cap(p)); if (view === 'me') me(); },
  journal: (_, b) => { const d = b.closest('.do'), a = $('textarea', d).value.trim(); if (!a) return toast('اكتب شيئا أولا'); S.journal.push({ q: d.dataset.ask, a, at: Date.now() }); save(); d.innerHTML = '<h3>حفظ في زادك</h3><p style="margin:0">أعانك الله عليه.</p>'; },
  tap: (_, b) => { let c = +b.dataset.c, n = +b.dataset.n; if (c >= n) return; b.dataset.c = ++c; b.style.setProperty('--pc', c / n * 100 + '%'); $('small', b).textContent = c === n ? 'تقبل الله' : num(n - c); today().d++; save(); navigator.vibrate?.(c === n ? [30, 40, 60] : 8); },
  x: closeStory, back: () => history.length > 1 ? history.back() : go('#/books'),
  smaller: () => font(-2), bigger: () => font(2),
  list: async () => { try { const b = R.b, t = await get(`data/books/${b.id}/toc.json`); sheet(`<h2>فهرس ${esc(b.t)}</h2>${t.map(([n, i, p, v]) => `<a class="row" href="#/book/${b.id}/${i}"><span>${esc(n)}</span><small>${b.vols > 1 ? num(v) + '/' : ''}${num(p)}</small></a>`).join('') || '<p class="dim">ليس لهذا الكتاب فهرس.</p>'}`); } catch { toast('تعذر فتح الفهرس'); } },
  up: async (_, b) => { if (R.busy) return; const m = R; m.busy = true; try { const d = await get(`data/books/${m.b.id}/${m.lo - 1}.json`), h = document.documentElement.scrollHeight; m.lo--; b.insertAdjacentHTML('afterend', blocks(d, m.b.s[m.lo])); if (!m.lo) b.remove(); scrollBy(0, document.documentElement.scrollHeight - h); } catch { toast('انقطع الاتصال'); } m.busy = false; },
  offline: async () => { if (!('serviceWorker' in navigator) || !navigator.serviceWorker.controller) return toast('يعمل هذا عند فتح التطبيق عبر https أو localhost'); const u = IX.books.flatMap(b => [`data/books/${b.id}/toc.json`, ...b.s.map((_, n) => `data/books/${b.id}/${n}.json`)]); let n = 0, bad = 0; const q = [...u]; await Promise.all([1, 2, 3, 4].map(async () => { while (q.length) { const x = q.pop(); try { (await fetch(x)).ok || bad++; } catch { bad++; } n++; const o = $('#off'); if (o) o.textContent = `${num(n)} من ${num(u.length)}`; } })); toast(bad ? 'لم يكتمل التحميل، أعد المحاولة' : 'المكتبة كلها معك الآن'); },
  export: () => download(new Blob([JSON.stringify(S)], { type: 'application/json' }), `zad-${day()}.json`),
  import: () => { const f = Object.assign(document.createElement('input'), { type: 'file', accept: '.json' }); f.onchange = async () => { try { const d = JSON.parse(await f.files[0].text()); if (!d || typeof d.likes !== 'object' || typeof d.saves !== 'object' || typeof d.days !== 'object') throw 0; for (const k in S) if (k in d && typeof d[k] === typeof S[k]) S[k] = d[k]; flush(); location.reload(); } catch { toast('هذا الملف ليس نسخة من زاد'); } }; f.click(); },
};
function font(d) { S.rf = Math.min(38, Math.max(16, S.rf + d)); $('#v-reader .text').style.setProperty('--rf', S.rf + 'px'); save(); }
document.addEventListener('click', e => {
  const t = e.target;
  if (t.id === 'sheet') return closeSheet();
  if (t.closest('#sheet a')) closeSheet(); if (t.closest('#story a')) closeStory();
  const b = t.closest('button'); if (!b) return; const d = b.dataset;
  if (d.do) return DO[d.do](BY[d.pid || b.closest('[data-id]')?.dataset.id], b);
  if (d.story) return openStory(d.story); if (d.open) return openPost(d.open);
  if (d.topic) { XT = d.topic; closeSheet(); if (view === 'explore') explore(); return go('#/explore'); }
  if ('chip' in d) { XT = d.chip; const l = $('.chips').scrollLeft; explore(); $('.chips').scrollLeft = l; }
  if (b.id === 'streak') go('#/me');
});
{ let last = 0, el; document.addEventListener('click', e => { const c = e.target.closest('.post .card,.reel .card'); if (!c) return; if (c === el && Date.now() - last < 320) { last = 0; like(BY[c.closest('[data-id]').dataset.id], true); const s = document.createElement('div'); s.innerHTML = icon('heart'); const h = s.firstChild; h.setAttribute('class', 'pop'); h.setAttribute('fill', 'currentColor'); c.append(h); setTimeout(() => h.remove(), 850); } else { last = Date.now(); el = c; } }); }
document.addEventListener('input', e => { if (e.target.id === 'q') explore(); if (e.target.id === 'auto') { S.auto = e.target.checked; save(); } });
document.addEventListener('keydown', e => { if (e.key === 'Escape') { closeSheet(); closeStory(); } if (ST && e.key === 'ArrowLeft') step(1); if (ST && e.key === 'ArrowRight') step(-1); });

/* ---------- routing: each tab keeps its place ---------- */
let view = 'feed'; const pos = {}; const go = h => location.hash = h;
const TABS = [['', 'home', 'الرئيسية', 'feed'], ['explore', 'search', 'استكشف', 'explore'], ['reels', 'reel', 'ومضات', 'reels'], ['books', 'book', 'المكتبة', 'books'], ['me', 'me', 'زادك', 'me']];
function route() {
  const [r, a, b, c] = location.hash.replace(/^#\/?/, '').split('/'); pos[view] = scrollY; closeSheet();
  if (r === 'author') { if (!IX.authors[a]) return go('#/'); const A = IX.authors[a]; show('explore'); $('#v-explore').innerHTML = ''; XT = ''; const mine = P.filter(p => BOOK[p.b].a === a);
    $('#v-explore').innerHTML = `<div class="pad"><div class="ph" style="padding:0 0 12px">${avatar(a)}<span><b>${esc(A.n)}</b><small>${esc(A.d)}</small></span></div><div class="shelf">${IX.books.filter(x => x.a === a).map(x => `<a href="#/book/${x.id}">${cover(x)}</a>`).join('')}</div></div><div class="grid mix">${mine.map(tile).join('')}</div>`; R = null; return scrollTo(0, 0); }
  const v = r === 'book' ? 'reader' : TABS.find(t => t[0] === r)?.[3] || 'feed'; show(v);
  if (v !== 'reader') R = null;
  if (v === 'reader') return reader(a, b, c);
  if (v === 'explore') { if (!$('#q')) $('#v-explore').innerHTML = ''; explore(); }
  if (v === 'reels') reels(); if (v === 'books') books(); if (v === 'me') me(); if (v === 'feed') stories();
  scrollTo(0, pos[v] || 0);
}
function show(v) { view = v; $$('main>section').forEach(s => s.hidden = s.id !== 'v-' + v); document.body.classList.toggle('full', v === 'reels' || v === 'reader'); $$('#tabs a').forEach(a => a.dataset.v === (v === 'reader' ? 'books' : v) ? a.setAttribute('aria-current', 'page') : a.removeAttribute('aria-current')); }
$('#tabs').innerHTML = TABS.map(([h, i, t, v]) => `<a href="#/${h}" data-v="${v}" aria-label="${t}">${icon(i)}</a>`).join('');
$('#tabs').addEventListener('click', e => { const a = e.target.closest('a'); if (a && a.dataset.v === view) { scrollTo({ top: 0, behavior: 'smooth' }); $('#v-reels').scrollTo?.({ top: 0 }); } });
history.scrollRestoration = 'manual';
(async () => {
  try {
    const [ix, posts, more_] = await Promise.all(['index', 'posts', 'more'].map(f => get(`data/${f}.json`)));
    IX = ix; P = [...posts, ...more_]; for (const p of P) BY[p.id] = p; for (const b of ix.books) BOOK[b.id] = b;
  } catch { $('#posts').innerHTML = '<p class="empty">تعذر تحميل النصوص. أعد فتح التطبيق.</p>'; return; }
  bar(); stories(); more(); addEventListener('hashchange', route); route();
  if ('serviceWorker' in navigator) navigator.serviceWorker.register('sw.js').catch(() => {});
})();
