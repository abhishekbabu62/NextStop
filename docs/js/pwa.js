(() => {
  if (!('serviceWorker' in navigator) || !window.isSecureContext) return;
  const base = new URL('./', document.baseURI);
  window.addEventListener('load', () => {
    navigator.serviceWorker.register(new URL('sw.js', base), { scope: base.pathname, updateViaCache: 'none' }).catch(() => {});
  });
})();
