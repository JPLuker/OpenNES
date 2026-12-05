(() => {
  const hero = document.querySelector('.hero');
  if (!hero || !('IntersectionObserver' in window)) return;
  const nav = document.querySelector('header.nav');
  if (!nav) return;
  document.documentElement.classList.add('scroll-nav');
  const show = state => nav.classList.toggle('visible', state);
  new IntersectionObserver(([entry]) => show(entry.boundingClientRect.bottom <= 0)).observe(hero);
})();
