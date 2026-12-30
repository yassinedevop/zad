// Network first so updates show at once; the cached copy answers when offline.
const C = 'zad-1', SHELL = ['./', 'index.html', 'app.css', 'app.js', 'manifest.webmanifest', 'icon-192.png', 'fonts/Amiri-Regular.ttf', 'fonts/Amiri-Bold.ttf', 'fonts/IBMPlexSansArabic-Regular.ttf', 'fonts/IBMPlexSansArabic-SemiBold.ttf', 'data/index.json', 'data/posts.json', 'data/more.json'];
self.addEventListener('install', e => e.waitUntil(caches.open(C).then(c => c.addAll(SHELL)).then(() => skipWaiting())));
self.addEventListener('activate', e => e.waitUntil(caches.keys().then(k => Promise.all(k.filter(x => x.startsWith('zad-') && x !== C).map(x => caches.delete(x)))).then(() => clients.claim())));
self.addEventListener('fetch', e => {
  if (e.request.method !== 'GET' || new URL(e.request.url).origin !== location.origin) return;
  e.respondWith((async () => {
    const c = await caches.open(C);
    try { const r = await fetch(e.request); if (r.ok) e.waitUntil(c.put(e.request, r.clone())); return r; }
    catch (err) { const hit = await c.match(e.request, { ignoreSearch: true }); if (hit) return hit; throw err; }
  })());
});
