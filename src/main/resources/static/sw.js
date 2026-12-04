const CACHE_NAME = 'nextstop-shell-v1';
const APP_BASE = new URL('.', self.registration.scope);
const SHELL_PATHS = [
  '', 'index.html', 'customer.html', 'account.html', 'admin.html', 'settings.html',
  'verify-email.html', 'reset-password.html', 'manifest.webmanifest', 'api.js',
  'css/style.css', 'landing.css', 'js/pwa.js', 'js/theme.js', 'js/customer.js',
  'js/admin.js', 'js/settings.js', 'js/verify-email.js', 'js/reset-password.js',
  'assets/nextstop-mark.svg', 'assets/nextstop-logo.svg',
  'assets/nextstop-app-icon-192.png', 'assets/nextstop-app-icon-512.png', 'assets/apple-touch-icon.png'
];
const localUrl = path => new URL(path, APP_BASE);

self.addEventListener('install', event => {
  event.waitUntil((async () => {
    const cache = await caches.open(CACHE_NAME);
    await Promise.all(SHELL_PATHS.map(async path => {
      const url = localUrl(path);
      try {
        const response = await fetch(url, { cache: 'reload' });
        if (response.ok) await cache.put(url, response);
      } catch { /* Optional shell assets must not block installation. */ }
    }));
    await self.skipWaiting();
  })());
});

self.addEventListener('activate', event => {
  event.waitUntil((async () => {
    const names = await caches.keys();
    await Promise.all(names.filter(name => name.startsWith('nextstop-shell-') && name !== CACHE_NAME).map(name => caches.delete(name)));
    await self.clients.claim();
  })());
});

self.addEventListener('fetch', event => {
  const request = event.request;
  const url = new URL(request.url);
  if (request.method !== 'GET' || url.origin !== APP_BASE.origin || !url.pathname.startsWith(APP_BASE.pathname) || url.pathname.includes('/api/') || url.pathname.includes('/actuator/')) return;
  event.respondWith((async () => {
    const cache = await caches.open(CACHE_NAME);
    try {
      const response = await fetch(request);
      if (response.ok) await cache.put(request, response.clone());
      return response;
    } catch {
      if (request.mode === 'navigate') return await cache.match(request) || await cache.match(localUrl('index.html')) || Response.error();
      return await cache.match(request) || Response.error();
    }
  })());
});
