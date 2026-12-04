(() => {
  const query = new URLSearchParams(location.search);
  const requestedFile = (query.get('next') || '').split(/[?#]/, 1)[0].split('/').filter(Boolean).pop();
  const nextFile = ['admin.html', 'settings.html'].includes(requestedFile) ? requestedFile : 'customer.html';
  const next = NS.page(nextFile);
  const login = document.getElementById('loginForm');
  const register = document.getElementById('registerForm');
  const loginTab = document.getElementById('loginTab');
  const registerTab = document.getElementById('registerTab');
  const request = (path, body) => NS.request('/api/auth/' + path, { method: 'POST', body });
  const toggle = showLogin => {
    login.hidden = !showLogin;
    register.hidden = showLogin;
    loginTab.classList.toggle('active', showLogin);
    registerTab.classList.toggle('active', !showLogin);
  };
  loginTab.addEventListener('click', () => toggle(true));
  registerTab.addEventListener('click', () => toggle(false));
  if (query.get('mode') === 'register') toggle(false);
  if (nextFile === 'admin.html') {
    registerTab.hidden = true;
    document.getElementById('loginHeading').textContent = 'Administrator sign in';
    toggle(true);
  }
  document.querySelectorAll('[data-show-password]').forEach(button => button.addEventListener('click', () => {
    const field = document.getElementById(button.dataset.showPassword);
    const show = field.type === 'password';
    field.type = show ? 'text' : 'password';
    button.textContent = show ? 'Hide' : 'Show';
    button.setAttribute('aria-label', show ? 'Hide password' : 'Show password');
  }));
  login.addEventListener('submit', async event => {
    event.preventDefault();
    const button = login.querySelector('button[type=submit]');
    const error = document.getElementById('loginError');
    button.disabled = true;
    error.textContent = '';
    try {
      const data = await request('login', Object.fromEntries(new FormData(login)));
      if (nextFile === 'admin.html' && !['ADMIN', 'SUPER_ADMIN'].includes(data.role)) {
        throw new Error('This account does not have administrator access.');
      }
      location.replace(next);
    } catch (failure) { error.textContent = failure.message; }
    finally { button.disabled = false; }
  });
  register.addEventListener('submit', async event => {
    event.preventDefault();
    const button = register.querySelector('button[type=submit]');
    const error = document.getElementById('registerError');
    button.disabled = true;
    error.textContent = '';
    try {
      const form = Object.fromEntries(new FormData(register));
      await request('register', form);
      toggle(true);
      login.elements.username.value = form.username;
      document.getElementById('loginError').textContent = 'Account created. You can now sign in.';
    } catch (failure) { error.textContent = failure.message; }
    finally { button.disabled = false; }
  });
})();
