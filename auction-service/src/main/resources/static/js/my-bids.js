(() => {
  const { api, el, money, when, timeLeft, photoOrPlaceholder, requireLogin, param } = Bidda;
  if (!requireLogin()) return;

  const list = document.getElementById('my-bids');
  const summary = document.getElementById('summary');
  const pagination = document.getElementById('pagination');
  const STATE_TEXT = { WINNING: 'Winning', OUTBID: 'Outbid', WON: 'Won', LOST: 'Lost' };

  function row(entry) {
    const a = entry.auction;
    const running = a.status === 'ACTIVE' || a.status === 'SCHEDULED';
    return el('a', { class: 'list-row', href: '/auction.html?id=' + a.id },
      photoOrPlaceholder(a),
      el('div', {},
        el('div', { class: 'title', text: a.title }),
        el('div', { class: 'muted small' },
          'Your highest bid ', el('strong', { text: money(entry.myHighestBid) }),
          ' · Current ', el('strong', { text: money(a.currentPrice) })),
        el('div', { class: 'muted small', text: running ? 'Ends in ' + timeLeft(a.endsAt) : 'Ended ' + when(a.endsAt) })),
      el('span', { class: 'badge badge-' + entry.state.toLowerCase(), text: STATE_TEXT[entry.state] }));
  }

  async function load(page) {
    list.replaceChildren(el('div', { class: 'empty', text: 'Loading...' }));
    try {
      const result = await api('/api/v1/me/bids?size=20&page=' + page);
      const winning = result.content.filter((entry) => entry.state === 'WINNING').length;
      const outbid = result.content.filter((entry) => entry.state === 'OUTBID').length;
      summary.textContent = result.totalElements + ' auctions · ' + winning + ' winning · ' + outbid + ' outbid';
      if (result.content.length === 0) {
        list.replaceChildren(el('div', { class: 'empty' },
          el('p', { text: "You haven't bid on anything yet." }),
          el('a', { class: 'btn', href: '/index.html', text: 'Browse auctions' })));
      } else {
        list.replaceChildren(...result.content.map(row));
      }
      pagination.replaceChildren();
      if (result.totalPages > 1) {
        pagination.append(
          el('button', { class: 'btn btn-secondary', type: 'button', disabled: result.page === 0, text: 'Previous',
            onclick: () => load(result.page - 1) }),
          el('span', { class: 'muted', text: 'Page ' + (result.page + 1) + ' of ' + result.totalPages }),
          el('button', { class: 'btn btn-secondary', type: 'button', disabled: result.page + 1 >= result.totalPages,
            text: 'Next', onclick: () => load(result.page + 1) }));
      }
    } catch (error) {
      list.replaceChildren(el('div', { class: 'empty', text: error.message }));
    }
  }

  load(Number(param('page')) || 0);
})();
