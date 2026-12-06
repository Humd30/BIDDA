(() => {
  const { api, el, money, when, timeLeft, statusBadge, photoOrPlaceholder, requireLogin, toast } = Bidda;
  if (!requireLogin()) return;

  const tiles = document.getElementById('tiles');
  const chips = document.getElementById('chips');
  const listings = document.getElementById('listings');
  const pagination = document.getElementById('pagination');

  const FILTERS = [
    ['', 'All'], ['ACTIVE', 'Live'], ['SCHEDULED', 'Upcoming'], ['DRAFT', 'Drafts'], ['ENDED', 'Ended'], ['CANCELLED', 'Cancelled']
  ];
  let status = '';

  async function loadSummary() {
    try {
      const s = await api('/api/v1/me/selling/summary');
      const tile = (value, text, highlight) => el('div', { class: 'card tile' + (highlight ? ' highlight' : '') },
        el('div', { class: 'value', text: value }), el('div', { class: 'label', text }));
      tiles.replaceChildren(
        tile(String(s.active), 'Live'),
        tile(String(s.scheduled), 'Upcoming'),
        tile(String(s.drafts), 'Drafts'),
        tile(String(s.ended), 'Ended'),
        tile(money(s.totalSales), 'Total sales', true));
    } catch (error) {
      tiles.replaceChildren(el('div', { class: 'muted', text: error.message }));
    }
  }

  function renderChips() {
    chips.replaceChildren(...FILTERS.map(([value, text]) => el('button', {
      type: 'button', class: 'chip' + (value === status ? ' active' : ''), text,
      onclick: () => { status = value; renderChips(); loadListings(0); }
    })));
  }

  function canCancel(auction) {
    return ['DRAFT', 'SCHEDULED', 'ACTIVE'].includes(auction.status) && auction.bidCount === 0;
  }

  async function cancel(auction) {
    if (!confirm('Cancel "' + auction.title + '"? This cannot be undone.')) return;
    try {
      await api('/api/v1/auctions/' + auction.id + '/cancel', { method: 'POST' });
      toast('Listing cancelled');
      loadSummary();
      loadListings(0);
    } catch (error) {
      toast(error.message);
    }
  }

  function statusLine(auction) {
    switch (auction.status) {
      case 'DRAFT': return 'Draft: add photos and publish to go live';
      case 'SCHEDULED': return 'Starts ' + when(auction.startsAt);
      case 'ACTIVE': return auction.bidCount + ' bids · ends in ' + timeLeft(auction.endsAt);
      case 'ENDED': return auction.bidCount ? 'Sold to ' + auction.highestBidder + ' for ' + money(auction.currentPrice) : 'Ended without bids';
      default: return 'Cancelled';
    }
  }

  function row(auction) {
    const actions = el('div', { class: 'actions' },
      auction.status === 'DRAFT'
        ? el('a', { class: 'btn btn-small', href: '/sell.html?id=' + auction.id, text: 'Continue' })
        : el('a', { class: 'btn btn-secondary btn-small', href: '/auction.html?id=' + auction.id, text: 'View' }),
      canCancel(auction)
        ? el('button', { class: 'btn btn-secondary btn-small', type: 'button', text: 'Cancel', onclick: () => cancel(auction) })
        : null);
    return el('div', { class: 'listing-row' },
      photoOrPlaceholder(auction),
      el('div', {},
        el('div', {}, statusBadge(auction.status)),
        el('div', { class: 'title', text: auction.title }),
        el('div', { class: 'muted small' },
          el('strong', { text: money(auction.currentPrice || auction.startingPrice) }), ' · ' + statusLine(auction))),
      actions);
  }

  async function loadListings(page) {
    listings.replaceChildren(el('div', { class: 'empty', text: 'Loading...' }));
    const query = new URLSearchParams({ page: String(page), size: '20' });
    if (status) query.set('status', status);
    try {
      const result = await api('/api/v1/me/selling/auctions?' + query.toString());
      if (result.content.length === 0) {
        listings.replaceChildren(el('div', { class: 'empty' },
          el('p', { text: status ? 'Nothing here yet.' : "You haven't listed anything yet." }),
          el('a', { class: 'btn btn-accent', href: '/sell.html', text: 'Sell your first item' })));
      } else {
        listings.replaceChildren(...result.content.map(row));
      }
      pagination.replaceChildren();
      if (result.totalPages > 1) {
        pagination.append(
          el('button', { class: 'btn btn-secondary', type: 'button', disabled: result.page === 0, text: 'Previous',
            onclick: () => loadListings(result.page - 1) }),
          el('span', { class: 'muted', text: 'Page ' + (result.page + 1) + ' of ' + result.totalPages }),
          el('button', { class: 'btn btn-secondary', type: 'button', disabled: result.page + 1 >= result.totalPages,
            text: 'Next', onclick: () => loadListings(result.page + 1) }));
      }
    } catch (error) {
      listings.replaceChildren(el('div', { class: 'empty', text: error.message }));
    }
  }

  renderChips();
  loadSummary();
  loadListings(0);
})();
