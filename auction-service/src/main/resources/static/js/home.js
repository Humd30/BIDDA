(() => {
  const { api, el, money, timeLeft, label, statusBadge, photoOrPlaceholder } = Bidda;
  const FILTER_KEYS = ['q', 'status', 'category', 'condition', 'city', 'minPrice', 'maxPrice', 'sort'];
  const PAGE_SIZE = 12;

  const form = document.getElementById('filters');
  const sortSelect = document.getElementById('sort');
  const results = document.getElementById('results');
  const pagination = document.getElementById('pagination');
  const title = document.getElementById('results-title');
  const count = document.getElementById('results-count');

  function currentParams() {
    return new URLSearchParams(location.search);
  }

  function fillOptions(select, values, format) {
    for (const value of values) select.append(el('option', { value, text: format(value) }));
  }

  async function loadFilterOptions() {
    try {
      const options = await api('/api/v1/auctions/filters');
      fillOptions(form.category, options.categories, label);
      fillOptions(form.condition, options.conditions, label);
      fillOptions(form.city, options.cities, (city) => city);
    } catch (e) {
      console.warn('Could not load filter options', e);
    }
  }

  function syncFormFromUrl() {
    const params = currentParams();
    for (const key of FILTER_KEYS) {
      const input = key === 'sort' ? sortSelect : form.elements[key];
      if (input) input.value = params.get(key) || (key === 'status' ? 'ACTIVE' : '');
    }
  }

  function navigate(params) {
    for (const [key, value] of [...params.entries()]) {
      if (value === '' || (key === 'status' && value === 'ACTIVE') || (key === 'page' && value === '0')) params.delete(key);
    }
    const query = params.toString();
    history.pushState(null, '', query ? '?' + query : location.pathname);
    load();
  }

  function paramsFromForm() {
    const params = new URLSearchParams();
    const q = currentParams().get('q');
    if (q) params.set('q', q);
    for (const key of FILTER_KEYS) {
      if (key === 'q') continue;
      const input = key === 'sort' ? sortSelect : form.elements[key];
      if (input && input.value) params.set(key, input.value);
    }
    return params;
  }

  function card(auction) {
    const ended = auction.status === 'ENDED' || auction.status === 'CANCELLED';
    const priceLabel = auction.currentPrice ? 'Current bid' : 'Starting at';
    return el('a', { class: 'card auction-card', href: '/auction.html?id=' + auction.id },
      photoOrPlaceholder(auction),
      el('div', { class: 'body' },
        el('div', {}, statusBadge(auction.status)),
        el('div', { class: 'title', text: auction.title }),
        el('div', { class: 'muted small', text: priceLabel }),
        el('div', { class: 'price', text: money(auction.currentPrice || auction.startingPrice) }),
        el('div', { class: 'meta' },
          el('span', { text: auction.city }),
          el('span', {
            class: ended ? null : 'countdown',
            'data-ends': ended ? null : (auction.status === 'SCHEDULED' ? auction.startsAt : auction.endsAt),
            'data-prefix': auction.status === 'SCHEDULED' ? 'Starts in ' : '',
            text: ended ? auction.bidCount + ' bids' : ''
          }))));
  }

  function tickCountdowns() {
    for (const node of document.querySelectorAll('[data-ends]')) {
      node.textContent = node.dataset.prefix + timeLeft(node.dataset.ends);
    }
  }

  function renderPagination(page) {
    pagination.replaceChildren();
    if (page.totalPages <= 1) return;
    const go = (target) => {
      const params = currentParams();
      params.set('page', String(target));
      navigate(params);
      window.scrollTo({ top: 0, behavior: 'smooth' });
    };
    pagination.append(
      el('button', { class: 'btn btn-secondary', type: 'button', disabled: page.page === 0, text: 'Previous',
        onclick: () => go(page.page - 1) }),
      el('span', { class: 'muted', text: 'Page ' + (page.page + 1) + ' of ' + page.totalPages }),
      el('button', { class: 'btn btn-secondary', type: 'button', disabled: page.page + 1 >= page.totalPages,
        text: 'Next', onclick: () => go(page.page + 1) }));
  }

  async function load() {
    syncFormFromUrl();
    const params = currentParams();
    const q = params.get('q');
    const status = params.get('status') || 'ACTIVE';
    title.textContent = q ? 'Results for "' + q + '"' : { ACTIVE: 'Live auctions', SCHEDULED: 'Upcoming auctions', ENDED: 'Ended auctions' }[status] || 'Auctions';

    const query = new URLSearchParams(params);
    query.set('size', String(PAGE_SIZE));
    results.replaceChildren(el('div', { class: 'empty', text: 'Loading...' }));
    try {
      const page = await api('/api/v1/auctions?' + query.toString());
      count.textContent = page.totalElements + (page.totalElements === 1 ? ' auction' : ' auctions');
      if (page.content.length === 0) {
        results.replaceChildren(el('div', { class: 'empty' }, 'No auctions match your search. Try removing a filter.'));
      } else {
        results.replaceChildren(...page.content.map(card));
      }
      renderPagination(page);
      tickCountdowns();
    } catch (e) {
      count.textContent = '';
      results.replaceChildren(el('div', { class: 'empty', text: e.message }));
      pagination.replaceChildren();
    }
  }

  form.addEventListener('submit', (event) => {
    event.preventDefault();
    navigate(paramsFromForm());
  });
  sortSelect.addEventListener('change', () => navigate(paramsFromForm()));
  form.status.addEventListener('change', () => navigate(paramsFromForm()));
  document.getElementById('clear-filters').addEventListener('click', () => {
    const params = new URLSearchParams();
    const q = currentParams().get('q');
    if (q) params.set('q', q);
    navigate(params);
  });
  window.addEventListener('popstate', load);

  const filtersToggle = document.getElementById('filters-toggle');
  const filtersPanel = document.getElementById('filters-panel');
  filtersToggle.addEventListener('click', () => {
    const open = filtersPanel.classList.toggle('open');
    filtersToggle.setAttribute('aria-expanded', String(open));
    filtersToggle.textContent = open ? 'Hide filters' : 'Show filters';
  });
  setInterval(tickCountdowns, 1000);

  loadFilterOptions().then(load);
})();
