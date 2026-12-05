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
  const host = document.querySelector('.game-gallery');
  if (!host) return;
  const track = host.querySelector('.gallery-track');
  const actions = host.querySelector('.gallery-actions');
  const count = track.children.length;
  const pause = actions.querySelector('[data-gallery="pause"]');
  const reduced = matchMedia('(prefers-reduced-motion: reduce)');
  let paused = reduced.matches;
  let inView = !('IntersectionObserver' in window);
  if (!inView) new IntersectionObserver(([entry]) => { inView = entry.isIntersecting; }, { threshold: .2 }).observe(host);
  const index = () => Math.round(track.scrollLeft / (track.clientWidth || 1));
  const sync = () => { actions.querySelector('output').value = (index() + 1) + ' / ' + count; };
  const updatePause = () => { pause.textContent = paused ? 'Play' : 'Pause'; };
  const go = (delta) => {
    const target = (index() + delta + count) % count;
    track.scrollTo({left: target * track.clientWidth, behavior: reduced.matches ? 'auto' : 'smooth'});
  };
  actions.addEventListener('click',e => {
    const option = e.target.closest('button')?.dataset.gallery;
    if (!option) return;
    if (option === 'pause') paused = !paused;
    else { paused = true; go(option === 'next' ? 1 : -1); }
    updatePause();
  });
  reduced.addEventListener('change',({matches})=>{if(matches){paused=true;updatePause();}});
  track.addEventListener('scroll', sync, {passive:true});
  track.addEventListener('pointerdown',()=>{paused=true;updatePause();},{passive:true});
  actions.hidden = false;
  updatePause();
  setInterval(()=>{if(inView && !paused && !document.hidden && !host.matches(':hover, :focus-within')) go(1);},5500);
})();
