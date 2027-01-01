/**
 * MeeraE Developer — Shared Navbar & Footer Injector
 * Ensures consistent navigation, sticky scroll behavior, active state, mobile menu, and dark mode across all public pages.
 */
(function () {
  document.addEventListener('DOMContentLoaded', async () => {
    const loader = document.getElementById('page-loader');
    if (loader) {
      setTimeout(() => loader.classList.add('hidden-loader'), 350);
    }

    const navMount = document.getElementById('site-navbar');
    const footerMount = document.getElementById('site-footer');
    const isHeroPage = document.body.dataset.hero === 'true';
    const currentPage = (window.location.pathname.split('/').pop() || 'index.html').toLowerCase();

    if (navMount) {
      navMount.innerHTML = renderNavbar(currentPage, isHeroPage);
      initNavbarScroll(isHeroPage);
      initMobileMenu();
      await syncAuthState();
    }

    if (footerMount) {
      footerMount.innerHTML = renderFooter();
    }

    if (window.AOS) {
      window.AOS.init({ duration: 800, once: true, offset: 60, easing: 'ease-out-cubic' });
    }
  });

  function activeClass(page, target) {
    return page === target ? 'active' : '';
  }

  function renderNavbar(currentPage, isHeroPage) {
    const initialMode = isHeroPage ? 'nav-transparent' : 'nav-solid';
    return `
    <header id="main-navbar" class="meerae-nav ${initialMode}">
      <div class="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 flex items-center justify-between">
        <!-- Left: Brand Logo & Name -->
        <a href="index.html" class="flex items-center gap-3 group">

		<div class="w-10 h-10 rounded-lg overflow-hidden shadow-lg group-hover:scale-105 transition-transform">
		    <img 
		        src="video/logo.png"
		        alt="MeeraE Developer Logo"
		        class="w-full h-full object-contain"
		    >
		</div>
          <div class="leading-tight">
            <span class="nav-brand-text font-serif-luxury text-xl sm:text-2xl font-bold tracking-wide block">MeeraE</span>
            <span class="text-[10px] uppercase tracking-[0.28em] text-[#AB2222] font-semibold block -mt-0.5">Developer</span>
          </div>
        </a>

        <!-- Right: Desktop Navigation -->
        <nav class="hidden lg:flex items-center gap-7">
          <a href="index.html#our-story" class="nav-link-item ${activeClass(currentPage, 'index.html')}">Our Story</a>
          <a href="about.html" class="nav-link-item ${activeClass(currentPage, 'about.html')}">About Us</a>
          <a href="projects.html" class="nav-link-item ${activeClass(currentPage, 'projects.html')}">Our Projects</a>
          <a href="blog.html" class="nav-link-item ${activeClass(currentPage, 'blog.html')}">Blogs</a>

          <button type="button" data-theme-toggle aria-label="Toggle Dark Mode"
            class="nav-icon-btn w-9 h-9 rounded-full border border-current/20 flex items-center justify-center hover:border-[#AB2222] hover:text-[#AB2222] transition-colors">
            <i data-theme-icon class="fa-solid fa-moon"></i>
          </button>

          <a href="enquiry.html" class="btn-brand px-5 py-2.5 rounded-full text-xs uppercase tracking-widest font-semibold">
            Enquire Now
          </a>

          <span id="nav-auth-slot">
            <a href="login.html" class="nav-link-item flex items-center gap-1.5 ${activeClass(currentPage, 'login.html')}">
              <i class="fa-regular fa-user text-[#AB2222]"></i> Sign In
            </a>
          </span>
        </nav>

        <!-- Mobile Controls -->
        <div class="flex lg:hidden items-center gap-3">
          <button type="button" data-theme-toggle aria-label="Toggle Dark Mode"
            class="nav-icon-btn w-9 h-9 rounded-full border border-current/20 flex items-center justify-center">
            <i data-theme-icon class="fa-solid fa-moon"></i>
          </button>
          <button type="button" id="mobile-menu-btn" aria-label="Open Menu"
            class="nav-icon-btn w-10 h-10 rounded-lg flex items-center justify-center text-xl">
            <i class="fa-solid fa-bars"></i>
          </button>
        </div>
      </div>

      <!-- Mobile Drawer -->
      <div id="mobile-drawer" class="mobile-drawer lg:hidden bg-[var(--bg-secondary)] border-t border-[var(--border-color)] mt-3 shadow-xl">
        <div class="px-6 py-5 flex flex-col gap-4 text-sm font-medium">
          <a href="index.html#our-story" class="hover:text-[#AB2222]">Our Story</a>
          <a href="about.html" class="hover:text-[#AB2222]">About Us</a>
          <a href="projects.html" class="hover:text-[#AB2222]">Our Projects</a>
          <a href="blog.html" class="hover:text-[#AB2222]">Blogs</a>
          <a href="contact.html" class="hover:text-[#AB2222]">Contact Us</a>
          <div class="pt-2 border-t border-[var(--border-color)] flex flex-col gap-3">
            <a href="enquiry.html" class="btn-brand text-center py-2.5 rounded-full text-xs uppercase tracking-widest font-semibold">Enquire Now</a>
            <a id="mobile-auth-link" href="login.html" class="btn-outline-brand text-center py-2.5 rounded-full text-xs uppercase tracking-widest font-semibold">Sign In</a>
          </div>
        </div>
      </div>
    </header>`;
  }

  function initNavbarScroll(isHeroPage) {
    const nav = document.getElementById('main-navbar');
    if (!nav) return;
    if (!isHeroPage) {
      nav.classList.remove('nav-transparent');
      nav.classList.add('nav-solid');
      return;
    }
    const onScroll = () => {
      if (window.scrollY > 60) {
        nav.classList.remove('nav-transparent');
        nav.classList.add('nav-solid');
      } else {
        nav.classList.add('nav-transparent');
        nav.classList.remove('nav-solid');
      }
    };
    window.addEventListener('scroll', onScroll, { passive: true });
    onScroll();
  }

  function initMobileMenu() {
    const btn = document.getElementById('mobile-menu-btn');
    const drawer = document.getElementById('mobile-drawer');
    if (!btn || !drawer) return;
    btn.addEventListener('click', () => {
      drawer.classList.toggle('open');
      const icon = btn.querySelector('i');
      if (icon) {
        icon.className = drawer.classList.contains('open') ? 'fa-solid fa-xmark' : 'fa-solid fa-bars';
      }
    });
  }

  async function syncAuthState() {
    try {
      const me = await window.MeeraEAPI.get('/api/auth/me');
      if (me && me.loggedIn) {
        const dashUrl = me.role === 'OWNER' ? 'owner/dashboard.html' : 'client/dashboard.html';
        const slot = document.getElementById('nav-auth-slot');
        const mobileLink = document.getElementById('mobile-auth-link');
        if (slot) {
          slot.innerHTML = `<a href="${dashUrl}" class="nav-link-item flex items-center gap-1.5 font-semibold"><i class="fa-solid fa-gauge-high text-[#AB2222]"></i> Dashboard</a>`;
        }
        if (mobileLink) {
          mobileLink.href = dashUrl;
          mobileLink.textContent = 'Go to Dashboard';
        }
      }
    } catch (_) {}
  }

  function renderFooter() {
    return `
    <footer class="bg-[#111113] text-neutral-300 pt-16 pb-8 border-t border-white/10">
      <div class="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
        <div class="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-10 pb-12 border-b border-white/10">
          <!-- Company Information -->
          <div>
            <div class="flex items-center gap-3 mb-4">
              <div class="w-10 h-10 rounded-lg bg-[#AB2222] flex items-center justify-center">
                <svg class="w-6 h-6 text-white" viewBox="0 0 32 32" fill="none" stroke="currentColor" stroke-width="2">
                  <path d="M4 28V12L16 4L28 12V28" stroke-linecap="round" stroke-linejoin="round"/>
                  <path d="M10 28V16L16 12L22 16V28" stroke-linecap="round" stroke-linejoin="round"/>
                  <path d="M16 4V28" stroke-linecap="round"/>
                </svg>
              </div>
              <div>
                <span class="font-serif-luxury text-2xl font-bold text-white block">MeeraE</span>
                <span class="text-[10px] uppercase tracking-[0.28em] text-[#AB2222] font-semibold block -mt-1">Developer</span>
              </div>
            </div>
            <p class="text-sm text-neutral-400 leading-relaxed mb-5">
              Crafting landmark residential estates and architectural icons where timeless craftsmanship meets contemporary luxury.
            </p>
            <div class="space-y-2 text-sm text-neutral-400">
              <p class="flex items-start gap-2.5"><i class="fa-solid fa-location-dot text-[#AB2222] mt-1"></i> MeeraE Developer,Otur ,Taluka  Junnar,  Dist  Pune,  412409</p>
              <p class="flex items-center gap-2.5"><i class="fa-solid fa-phone text-[#AB2222]"></i> +91 9322615895</p>
              <p class="flex items-center gap-2.5"><i class="fa-solid fa-envelope text-[#AB2222]"></i> meeraedeveloper@gmail.com</p>
            </div>
          </div>

          <!-- Quick Links -->
          <div>
            <h4 class="text-white font-semibold uppercase tracking-widest text-xs mb-5">Quick Links</h4>
            <ul class="space-y-3 text-sm">
              <li><a href="index.html#our-story" class="hover:text-[#AB2222] transition-colors">Our Story</a></li>
              <li><a href="about.html" class="hover:text-[#AB2222] transition-colors">About Us</a></li>
              <li><a href="projects.html" class="hover:text-[#AB2222] transition-colors">Our Projects</a></li>
              <li><a href="blog.html" class="hover:text-[#AB2222] transition-colors">Blogs</a></li>
              <li><a href="contact.html" class="hover:text-[#AB2222] transition-colors">Contact Us</a></li>
              <li><a href="enquiry.html" class="hover:text-[#AB2222] transition-colors">Enquire Now</a></li>
            </ul>
          </div>

          <!-- Other Links -->
          <div>
            <h4 class="text-white font-semibold uppercase tracking-widest text-xs mb-5">Portals & Legal</h4>
            <ul class="space-y-3 text-sm">
              <li><a href="privacy.html" class="hover:text-[#AB2222] transition-colors">Privacy Policy</a></li>
              <li><a href="terms.html" class="hover:text-[#AB2222] transition-colors">Terms and Conditions</a></li>
              <li><a href="login.html?role=client" class="hover:text-[#AB2222] transition-colors">Client Login</a></li>
              <li><a href="login.html?role=owner" class="hover:text-[#AB2222] transition-colors">Owner Login</a></li>
              <li><a href="register.html" class="hover:text-[#AB2222] transition-colors">Client Registration</a></li>
            </ul>
          </div>

          <!-- Social Media -->
          <div>
            <h4 class="text-white font-semibold uppercase tracking-widest text-xs mb-5">Connect With Us</h4>
            <p class="text-sm text-neutral-400 mb-4">Follow our architectural milestones, interior showcases, and new launches.</p>
            <div class="flex items-center gap-3">
              <a href="https://instagram.com" target="_blank" rel="noopener" aria-label="Instagram"
                class="w-10 h-10 rounded-full bg-white/5 border border-white/10 flex items-center justify-center hover:bg-[#AB2222] hover:border-[#AB2222] hover:text-white transition-all">
                <i class="fa-brands fa-instagram"></i>
              </a>
              <a href="https://facebook.com" target="_blank" rel="noopener" aria-label="Facebook"
                class="w-10 h-10 rounded-full bg-white/5 border border-white/10 flex items-center justify-center hover:bg-[#AB2222] hover:border-[#AB2222] hover:text-white transition-all">
                <i class="fa-brands fa-facebook-f"></i>
              </a>
              <a href="https://linkedin.com" target="_blank" rel="noopener" aria-label="LinkedIn"
                class="w-10 h-10 rounded-full bg-white/5 border border-white/10 flex items-center justify-center hover:bg-[#AB2222] hover:border-[#AB2222] hover:text-white transition-all">
                <i class="fa-brands fa-linkedin-in"></i>
              </a>
              <a href="https://youtube.com" target="_blank" rel="noopener" aria-label="YouTube"
                class="w-10 h-10 rounded-full bg-white/5 border border-white/10 flex items-center justify-center hover:bg-[#AB2222] hover:border-[#AB2222] hover:text-white transition-all">
                <i class="fa-brands fa-youtube"></i>
              </a>
            </div>
          </div>
        </div>

        <div class="pt-8 flex flex-col sm:flex-row items-center justify-between gap-4 text-xs text-neutral-500">
          <p>Copyright &copy; 2026 MeeraE Developer. All Rights Reserved.</p>
          <p>Crafted with Precision &bull; Luxury Real Estate &amp; Construction</p>
        </div>
      </div>
    </footer>`;
  }
})();
