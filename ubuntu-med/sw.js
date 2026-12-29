/* Ubuntu Med sin internet. Subir VERSION cuando cambie algo de fonts/, icons/, img/ o vendor/;
   index.html se pide siempre a la red primero, asi que se actualiza solo.
   Las caches son de todo el dominio: aca solo se tocan las que empiezan con PREFIJO. */
const PREFIJO = 'ubuntu-med-', VERSION = PREFIJO + '2';
const BASE = ['./', 'manifest.webmanifest', 'icons/icon-192.png', 'fonts/figtree-latin.woff2', 'fonts/figtree-latin-ext.woff2',
  'fonts/figtree-extra.woff2', 'fonts/literata-latin.woff2', 'fonts/literata-latin-ext.woff2', 'vendor/pdf.min.js', 'vendor/pdf.worker.min.js',
  'vendor/mammoth.browser.min.js', ...['vacunas', 'neonato-alarma', 'edad-gestacional', 'rodilla', 'sanders', 'barthel', 'katz'].map(n => 'img/' + n + '.webp')];

self.addEventListener('install', e => {
  e.waitUntil(caches.open(VERSION).then(c => c.addAll(BASE.map(u => new Request(u, { cache: 'reload' })))).then(() => self.skipWaiting()));
});

self.addEventListener('activate', e => {
  e.waitUntil(caches.keys()
    .then(ks => Promise.all(ks.filter(k => k.startsWith(PREFIJO) && k !== VERSION).map(k => caches.delete(k))))
    .then(() => self.clients.claim()));
});

/* Red con limite de tiempo: con mala senal abre la copia guardada en vez de quedar en blanco */
async function pagina() {
  const cache = await caches.open(VERSION), corte = new AbortController(), t = setTimeout(() => corte.abort(), 4000);
  try {
    const r = await fetch('./', { cache: 'no-cache', signal: corte.signal });
    if (!r.ok) throw Error(r.status);
    await cache.put('./', r.clone());
    return r;
  } catch {
    return (await cache.match('./')) || Response.error();
  } finally { clearTimeout(t); }
}

async function archivo(req) {
  const cache = await caches.open(VERSION), hit = await cache.match(req, { ignoreSearch: true });
  if (hit) return hit;
  const r = await fetch(req);
  if (r.ok) cache.put(req, r.clone());
  return r;
}

self.addEventListener('fetch', e => {
  const { request: req } = e;
  /* La biblioteca ya queda guardada en IndexedDB: guardarla tambien aca ocuparia el doble */
  if (req.method !== 'GET' || !req.url.startsWith(self.registration.scope) || req.url.includes('/biblioteca-')) return;
  e.respondWith(req.mode === 'navigate' ? pagina() : archivo(req));
});
