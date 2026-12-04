(() => {
  const key = 'nextstop-theme';
  const readTheme = () => localStorage.getItem(key) === 'dark' ? 'dark' : 'light';
  const setTheme = (value) => {
    const theme = value === 'dark' ? 'dark' : 'light';
    document.documentElement.dataset.theme = theme;
    localStorage.setItem(key, theme);
    document.querySelectorAll('[data-theme-toggle]').forEach((control) => {
      control.checked = theme === 'dark';
      control.setAttribute('aria-checked', String(theme === 'dark'));
      control.setAttribute('aria-label', theme === 'dark' ? 'Switch to light mode' : 'Switch to dark mode');
      const label = control.closest('.landing-theme-toggle')?.querySelector('.theme-switch-label');
      if (label) label.textContent = theme === 'dark' ? 'Dark' : 'Light';
    });
  };
  document.documentElement.dataset.theme = readTheme();
  document.addEventListener('DOMContentLoaded', () => {
    setTheme(readTheme());
    document.querySelectorAll('[data-theme-toggle]').forEach((control) => {
      control.addEventListener('change', () => setTheme(control.checked ? 'dark' : 'light'));
    });
  });
  window.nextStopTheme = { set: setTheme, get: readTheme };
})();
