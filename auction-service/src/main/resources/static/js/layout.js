(() => {
  const { el, currentUser, clearSession, param } = Bidda;

  function renderHeader() {
    const host = document.getElementById('site-header');
    if (!host) return;
    const page = document.body.dataset.page;
    const user = currentUser();

    const search = el('form', { class: 'header-search', role: 'search', action: '/index.html' },
      el('input', { name: 'q', type: 'search', placeholder: 'Search bikes, phones, watches...', 'aria-label': 'Search auctions' }),
      el('button', { type: 'submit', text: 'Search' }));
    if (page === 'home') search.querySelector('input').value = param('q') || '';

    const nav = el('nav', { class: 'nav' },
      el('a', { href: '/index.html', class: page === 'home' ? 'active' : null, text: 'Browse' }),
      user ? el('a', { href: '/my-bids.html', class: page === 'my-bids' ? 'active' : null, text: 'My bids' }) : null,
      user ? el('a', { href: '/selling.html', class: page === 'selling' ? 'active' : null, text: 'Selling' }) : null,
      el('a', { class: 'btn btn-accent btn-small', href: user ? '/sell.html' : '/login.html?next=' + encodeURIComponent('/sell.html'), text: 'Sell' }),
      user
        ? [el('span', { class: 'user', text: user.username }),
           el('button', { class: 'link-button', type: 'button', text: 'Log out',
             onclick: () => { clearSession(); location.href = '/index.html'; } })]
        : el('a', { href: Bidda.loginUrl(), class: page === 'login' ? 'active' : null, text: 'Log in' }));

    host.className = 'site-header';
    host.replaceChildren(el('div', { class: 'container' },
      el('a', { class: 'logo', href: '/index.html' }, 'Bid', el('span', { text: 'da' })),
      page === 'login' ? null : search,
      nav));
  }

  renderHeader();
})();
