(() => {
  const hero = document.querySelector('.hero');
  if (!hero || !('IntersectionObserver' in window)) return;
  const nav = document.querySelector('header.nav');
  if (!nav) return;
  document.documentElement.classList.add('scroll-nav');
  const show = state => nav.classList.toggle('visible', state);
  new IntersectionObserver(([entry]) => show(entry.boundingClientRect.bottom <= 0)).observe(hero);
})();
(() => {
  const ribbon = document.querySelector('.game-ribbon');
  if (!ribbon) return;
  const reel = ribbon.querySelector('.game-reel');
  const group = reel.firstElementChild;
  const duplicate = group.cloneNode(true);
  duplicate.setAttribute('aria-hidden','true');
  reel.append(duplicate);
  reel.dataset.motion = '';
  const reduced = matchMedia('(prefers-reduced-motion: reduce)');
  let paused = false;
  let visible = !('IntersectionObserver' in window);
  const sync = () => {
    reel.dataset.playing = String(visible && !paused && !reduced.matches && !document.hidden);
    ribbon.tabIndex = reduced.matches ? -1 : 0;
    ribbon.setAttribute('role', reduced.matches ? 'group' : 'button');
    ribbon.setAttribute('aria-label', reduced.matches ? 'Featured NES homebrew' : 'Featured NES homebrew. Tap or press Enter to pause or resume scrolling.');
    if (reduced.matches) ribbon.removeAttribute('aria-pressed');
    else ribbon.setAttribute('aria-pressed',String(paused));
  };
  const toggle = () => {
    if (reduced.matches) return;
    paused = !paused;
    sync();
  };
  if ('IntersectionObserver' in window) new IntersectionObserver(([entry]) => {
    visible = entry.isIntersecting;
    sync();
  }).observe(ribbon);
  ribbon.addEventListener('click',toggle);
  ribbon.addEventListener('keydown',e => {
    if (e.key === 'Enter' || e.key === ' ') {e.preventDefault();toggle();}
  });
  reduced.addEventListener('change',sync);
  document.addEventListener('visibilitychange',sync);
  sync();
})();
