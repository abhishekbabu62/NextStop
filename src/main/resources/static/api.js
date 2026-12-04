(() => {
  let csrfToken = null;
  const apiBase = String(window.NS_API_BASE_URL || '').trim().replace(/\/+$/, '');
  const apiUrl = path => {
    if (/^https?:\/\//i.test(path)) return path;
    if (/YOUR[-_ ]?BACKEND|YOUR[-_ ]?API/i.test(apiBase)) {
      throw new Error('Set the Java backend address in docs/js/deployment-config.js before using the GitHub Pages site.');
    }
    return apiBase + (String(path).startsWith('/') ? path : `/${path}`);
  };
  const page = path => new URL(path, document.baseURI).href;
  const pagePath = path => new URL(path, document.baseURI).pathname;
  async function csrf() {
    const response = await fetch(apiUrl('/api/auth/csrf'), { credentials: 'include', cache: 'no-store' });
    const data = await response.json().catch(() => ({}));
    if (!response.ok || !data.token) throw new Error('Could not establish a secure session. Reload the page and try again.');
    csrfToken = data.token;
    return csrfToken;
  }
  async function request(path, options = {}) {
    const method = (options.method || 'GET').toUpperCase();
    const headers = new Headers(options.headers || {});
    if (options.body !== undefined) headers.set('Content-Type', 'application/json');
    if (!['GET', 'HEAD', 'OPTIONS'].includes(method)) headers.set('X-XSRF-TOKEN', await csrf());
    const response = await fetch(apiUrl(path), {
      ...options, method, headers, credentials: 'include', cache: 'no-store',
      body: options.body === undefined ? undefined : JSON.stringify(options.body)
    });
    if (response.status === 204) return null;
    const data = await response.json().catch(() => ({}));
    if (!response.ok) {
      const error = new Error(data.error || `Request failed (${response.status}).`);
      error.status = response.status;
      throw error;
    }
    return data;
  }
  async function user() {
    try { return await request('/api/auth/me'); }
    catch (error) { if (error.status === 401) return null; throw error; }
  }
  window.NS = { request, user, csrf, page, pagePath, apiUrl };
})();
