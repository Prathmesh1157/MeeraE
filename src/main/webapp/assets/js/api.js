/**
 * MeeraE Developer — API & Toast Notification Helpers
 */
(function () {
  // Compute app context root (e.g. "/MeeraE" or "")
  function getBasePath() {
    const parts = window.location.pathname.split('/').filter(Boolean);
    if (parts.length > 0 && !parts[0].endsWith('.html') && parts[0] !== 'client' && parts[0] !== 'owner') {
      return '/' + parts[0];
    }
    return '';
  }

  const BASE = getBasePath();

  window.MeeraEAPI = {
    base: BASE,
    url(path) {
      if (!path) return BASE;
      if (path.startsWith('http://') || path.startsWith('https://')) return path;
      return BASE + (path.startsWith('/') ? path : '/' + path);
    },
    async get(path) {
      const res = await fetch(this.url(path), { credentials: 'same-origin' });
      const data = await res.json().catch(() => ({}));
      if (!res.ok) throw new Error(data.message || 'Request failed');
      return data;
    },
    async postForm(path, formDataOrParams) {
      if (window.location.protocol === 'file:') {
        throw new Error('Open this app via Apache Tomcat (http://localhost:8080/MeeraE/), not as a local file.');
      }
      let body;
      if (formDataOrParams instanceof FormData) {
        let hasFile = false;
        for (const [, val] of formDataOrParams.entries()) {
          if (val instanceof File && val.size > 0) {
            hasFile = true;
            break;
          }
        }
        body = hasFile ? formDataOrParams : new URLSearchParams(formDataOrParams);
      } else {
        body = new URLSearchParams(formDataOrParams);
      }
      const res = await fetch(this.url(path), {
        method: 'POST',
        credentials: 'same-origin',
        body
      });
      const data = await res.json().catch(() => ({}));
      if (!res.ok) {
        if (res.status === 404 || res.status === 405) {
          throw new Error(`Backend servlet not found (HTTP ${res.status}). Run the project on Apache Tomcat 10.1 at http://localhost:8080/MeeraE/`);
        }
        throw new Error(data.message || `Request failed (HTTP ${res.status})`);
      }
      return data;
    },
    toast(message, type = 'success') {
      let container = document.getElementById('meerae-toast-container');
      if (!container) {
        container = document.createElement('div');
        container.id = 'meerae-toast-container';
        container.className = 'fixed bottom-6 right-6 z-[2000] flex flex-col gap-3 max-w-sm';
        document.body.appendChild(container);
      }
      const el = document.createElement('div');
      const bg = type === 'error'
        ? 'bg-[#AB2222] text-white'
        : 'bg-neutral-900 dark:bg-white text-white dark:text-neutral-900 border border-[#AB2222]/40';
      el.className = `${bg} px-5 py-3.5 rounded-xl shadow-2xl flex items-center gap-3 text-sm font-medium transition-all duration-300 translate-y-4 opacity-0`;
      const icon = type === 'error' ? 'fa-circle-exclamation' : 'fa-circle-check';
      el.innerHTML = `<i class="fa-solid ${icon} text-base"></i><span>${escapeHtml(message)}</span>`;
      container.appendChild(el);
      requestAnimationFrame(() => {
        el.classList.remove('translate-y-4', 'opacity-0');
      });
      setTimeout(() => {
        el.classList.add('translate-y-4', 'opacity-0');
        setTimeout(() => el.remove(), 350);
      }, 3600);
    },
    escapeHtml
  };

  function escapeHtml(str) {
    if (str === null || str === undefined) return '';
    return String(str)
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;')
      .replace(/'/g, '&#39;');
  }
})();
