/**
 * MeeraE Developer — Shared Dashboard Shell (Client & Owner Portals)
 */
(function () {
  const CLIENT_LINKS = [
    { href: 'dashboard.html', icon: 'fa-gauge-high', label: 'Dashboard Overview' },
    { href: 'profile.html', icon: 'fa-user-tie', label: 'My Profile' },
    { href: 'agreements.html', icon: 'fa-file-contract', label: 'My Agreements' },
    { href: 'documents.html', icon: 'fa-file-arrow-down', label: 'Download Documents' },
    { href: 'complaints.html', icon: 'fa-comment-dots', label: 'Complaints' }
  ];

  const OWNER_LINKS = [
    { href: 'dashboard.html', icon: 'fa-chart-line', label: 'Dashboard Overview' },
    { href: 'manage-clients.html', icon: 'fa-users', label: 'Manage Clients' },
    { href: 'manage-projects.html', icon: 'fa-building', label: 'Manage Projects' },
    { href: 'manage-agreements.html', icon: 'fa-file-signature', label: 'Manage Agreements' },
    { href: 'manage-complaints.html', icon: 'fa-screwdriver-wrench', label: 'Manage Complaints' },
    { href: 'manage-enquiries.html', icon: 'fa-envelope-open-text', label: 'Manage Enquiries' },
    { href: 'manage-documents.html', icon: 'fa-folder-open', label: 'Manage Documents' },
    { href: 'manage-blogs.html', icon: 'fa-newspaper', label: 'Manage Blogs' },
    { href: 'profile.html', icon: 'fa-user-shield', label: 'Profile Management' }
  ];

  window.MeeraEDashboard = {
    async init(portalType, pageTitle) {
      const mount = document.getElementById('dashboard-shell');
      const current = (window.location.pathname.split('/').pop() || 'dashboard.html').toLowerCase();
      const links = portalType === 'OWNER' ? OWNER_LINKS : CLIENT_LINKS;
      const portalLabel = portalType === 'OWNER' ? 'Owner Administration' : 'Client Portal';

      if (mount) {
        mount.innerHTML = renderSidebar(links, current, portalLabel) + renderTopbar(pageTitle);
      }

      // Wire mobile sidebar toggle
      const toggleBtn = document.getElementById('dash-mobile-btn');
      const sidebar = document.getElementById('dash-sidebar');
      const overlay = document.getElementById('dash-overlay');
      if (toggleBtn && sidebar && overlay) {
        const toggle = () => {
          sidebar.classList.toggle('-translate-x-full');
          overlay.classList.toggle('hidden');
        };
        toggleBtn.addEventListener('click', toggle);
        overlay.addEventListener('click', toggle);
      }

      // Wire logout
      document.querySelectorAll('[data-logout-btn]').forEach((btn) => {
        btn.addEventListener('click', async () => {
          try {
            await MeeraEAPI.postForm('/api/auth/logout', {});
          } catch (_) {}
          window.location.href = '../login.html';
        });
      });

      // Verify auth session
      try {
        const me = await MeeraEAPI.get('/api/auth/me');
        if (!me || !me.loggedIn || me.role !== portalType) {
          window.location.href = '../login.html?error=auth';
          return null;
        }
        const nameEl = document.getElementById('dash-user-name');
        if (nameEl) nameEl.textContent = me.fullName || me.username;
        return me;
      } catch (_) {
        window.location.href = '../login.html?error=auth';
        return null;
      }
    },
    statusBadge(status) {
      const s = (status || '').toLowerCase();
      if (s === 'resolved' || s === 'active' || s === 'completed' || s === 'closed') {
        return `<span class="badge badge-resolved">${MeeraEAPI.escapeHtml(status)}</span>`;
      }
      if (s === 'in progress' || s === 'contacted' || s === 'site visit scheduled') {
        return `<span class="badge badge-progress">${MeeraEAPI.escapeHtml(status)}</span>`;
      }
      if (s === 'rejected' || s === 'blocked') {
        return `<span class="badge badge-rejected">${MeeraEAPI.escapeHtml(status)}</span>`;
      }
      return `<span class="badge badge-pending">${MeeraEAPI.escapeHtml(status || 'Pending')}</span>`;
    },
    formatDate(ts) {
      if (!ts) return '—';
      try {
        return new Date(ts).toLocaleDateString('en-IN', { day: '2-digit', month: 'short', year: 'numeric' });
      } catch (_) {
        return ts;
      }
    },
    formatBytes(bytes) {
      if (!bytes) return '—';
      if (bytes < 1024) return bytes + ' B';
      if (bytes < 1024 * 1024) return (bytes / 1024).toFixed(1) + ' KB';
      return (bytes / (1024 * 1024)).toFixed(2) + ' MB';
    }
  };

  function renderSidebar(links, current, portalLabel) {
    const itemsHtml = links.map((l) => {
      const active = current === l.href
        ? 'bg-[#AB2222] text-white shadow-lg shadow-[#AB2222]/25'
        : 'text-[var(--text-secondary)] hover:bg-[var(--bg-muted)] hover:text-[#AB2222]';
      return `
        <a href="${l.href}" class="flex items-center gap-3 px-4 py-3 rounded-xl text-sm font-medium transition-all ${active}">
          <i class="fa-solid ${l.icon} w-5 text-center"></i>
          <span>${l.label}</span>
        </a>`;
    }).join('');

    return `
      <div id="dash-overlay" class="fixed inset-0 bg-black/50 z-40 hidden lg:hidden"></div>
      <aside id="dash-sidebar" class="fixed top-0 left-0 bottom-0 w-72 bg-[var(--bg-secondary)] border-r border-[var(--border-color)] z-50 flex flex-col transform -translate-x-full lg:translate-x-0 transition-transform duration-300">
        <div class="p-6 border-b border-[var(--border-color)] flex items-center justify-between">
          <a href="../index.html" class="flex items-center gap-3">

		  <div class="w-10 h-10 rounded-lg overflow-hidden shadow-lg group-hover:scale-105 transition-transform">
		  		    <img 
		  		        src="video/logo.png"
		  		        alt="MeeraE Developer Logo"
		  		        class="w-full h-full object-contain"
		  		    >
		  		</div>
            <div>
              <span class="font-serif-luxury text-xl font-bold block leading-none">MeeraE</span>
              <span class="text-[10px] uppercase tracking-[0.22em] text-[#AB2222] font-semibold">${portalLabel}</span>
            </div>
          </a>
        </div>

        <nav class="flex-1 p-4 space-y-1.5 overflow-y-auto">
          ${itemsHtml}
        </nav>

        <div class="p-4 border-t border-[var(--border-color)] space-y-2">
          <a href="../index.html" class="flex items-center gap-3 px-4 py-2.5 rounded-xl text-xs uppercase tracking-wider font-semibold text-[var(--text-muted)] hover:text-[#AB2222]">
            <i class="fa-solid fa-globe w-5 text-center"></i> Public Website
          </a>
          <button type="button" data-logout-btn class="w-full flex items-center gap-3 px-4 py-3 rounded-xl text-sm font-semibold text-[#AB2222] hover:bg-[#AB2222]/10 transition-colors">
            <i class="fa-solid fa-right-from-bracket w-5 text-center"></i> Logout
          </button>
        </div>
      </aside>`;
  }

  function renderTopbar(pageTitle) {
    return `
      <header class="lg:pl-72 sticky top-0 z-30 bg-[var(--bg-secondary)]/90 backdrop-blur-md border-b border-[var(--border-color)]">
        <div class="px-4 sm:px-8 h-16 flex items-center justify-between">
          <div class="flex items-center gap-3">
            <button type="button" id="dash-mobile-btn" class="lg:hidden w-10 h-10 rounded-lg border border-[var(--border-color)] flex items-center justify-center">
              <i class="fa-solid fa-bars"></i>
            </button>
            <h1 class="font-serif-luxury text-2xl font-bold">${pageTitle}</h1>
          </div>

          <div class="flex items-center gap-3">
            <button type="button" data-theme-toggle aria-label="Toggle Theme"
              class="w-9 h-9 rounded-full border border-[var(--border-color)] flex items-center justify-center hover:border-[#AB2222]">
              <i data-theme-icon class="fa-solid fa-moon"></i>
            </button>
            <div class="hidden sm:flex items-center gap-2.5 pl-3 border-l border-[var(--border-color)]">
              <div class="w-8 h-8 rounded-full bg-[#AB2222]/15 text-[#AB2222] flex items-center justify-center text-xs font-bold">
                <i class="fa-solid fa-user"></i>
              </div>
              <span id="dash-user-name" class="text-sm font-semibold">Loading...</span>
            </div>
          </div>
        </div>
      </header>`;
  }
})();
