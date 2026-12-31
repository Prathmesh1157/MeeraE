/**
 * MeeraE Developer — Light & Dark Mode Controller
 */
(function () {
  const STORAGE_KEY = 'meerae_theme';
  const html = document.documentElement;

  function applyTheme(theme) {
    if (theme === 'dark') {
      html.classList.add('dark');
    } else {
      html.classList.remove('dark');
    }
    updateToggleIcons(theme);
  }

  function updateToggleIcons(theme) {
    document.querySelectorAll('[data-theme-icon]').forEach((el) => {
      el.className = theme === 'dark'
        ? 'fa-solid fa-sun text-amber-400'
        : 'fa-solid fa-moon';
    });
  }

  const saved = localStorage.getItem(STORAGE_KEY) || 'light';
  applyTheme(saved);

  window.MeeraETheme = {
    toggle() {
      const next = html.classList.contains('dark') ? 'light' : 'dark';
      localStorage.setItem(STORAGE_KEY, next);
      applyTheme(next);
    },
    current() {
      return html.classList.contains('dark') ? 'dark' : 'light';
    }
  };

  document.addEventListener('DOMContentLoaded', () => {
    updateToggleIcons(window.MeeraETheme.current());
    document.addEventListener('click', (e) => {
      const btn = e.target.closest('[data-theme-toggle]');
      if (btn) {
        window.MeeraETheme.toggle();
      }
    });
  });
})();
