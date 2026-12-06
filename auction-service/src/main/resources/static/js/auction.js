(() => {
  const { api, el, money, when, timeLeft, label, statusBadge, toast, param, currentUser, token, loginUrl } = Bidda;

  const root = document.getElementById('auction-root');
  const id = Number(param('id'));
  const me = currentUser();

  const state = {
    auction: null,
    bids: [],
    myIds: new Set(),
    leading: false,
    myHighest: null,
    pendingAmount: null,
    notice: null,
    live: false,
    selectedPhoto: 0
  };

  const refs = {};

  function isSeller() {
    return me && state.auction && me.username === state.auction.sellerUsername;
  }

  function biddingOpen() {
    const a = state.auction;
    const now = Date.now();
    return (a.status === 'ACTIVE' || a.status === 'SCHEDULED')
      && now >= new Date(a.startsAt).getTime() && now < new Date(a.endsAt).getTime();
  }

  function gallery() {
    const photos = state.auction.photoUrls || [];
    const main = el('div', { class: 'main-photo' },
      photos.length ? el('img', { src: photos[state.selectedPhoto], alt: state.auction.title }) : label(state.auction.category));
    const thumbs = el('div', { class: 'thumbs' }, photos.map((url, index) =>
      el('button', {
        type: 'button', class: index === state.selectedPhoto ? 'selected' : null, 'aria-label': 'Photo ' + (index + 1),
        onclick: () => { state.selectedPhoto = index; refs.gallery.replaceWith(refs.gallery = gallery()); }
      }, el('img', { src: url, alt: '' }))));
    return el('div', { class: 'gallery' }, main, photos.length > 1 ? thumbs : null);
  }

  function noticeNode() {
    if (!state.notice) return null;
    return el('div', { class: 'notice notice-' + state.notice.kind, role: 'status', text: state.notice.text });
  }

  function bidForm() {
    const a = state.auction;
    if (a.status === 'ENDED') {
      const text = a.bidCount === 0 ? 'This auction ended without bids.'
        : state.leading ? 'You won this auction at ' + money(a.currentPrice) + '!'
        : 'Sold to ' + a.highestBidder + ' for ' + money(a.currentPrice) + '.';
      return el('div', { class: 'notice ' + (state.leading ? 'notice-success' : 'notice-info'), text });
    }
    if (a.status === 'CANCELLED') return el('div', { class: 'notice notice-danger', text: 'The seller cancelled this auction.' });
    if (isSeller()) return el('div', { class: 'notice notice-info', text: 'This is your listing. You cannot bid on it.' });
    if (!token()) return el('a', { class: 'btn btn-accent btn-block', href: loginUrl(), text: 'Log in to bid' });
    if (!biddingOpen()) {
      const notStarted = Date.now() < new Date(a.startsAt).getTime();
      return el('div', { class: 'notice notice-info', text: notStarted ? 'Bidding opens ' + when(a.startsAt) + '.' : 'Bidding is closing...' });
    }

    const min = Number(a.nextMinimumBid);
    const step = Number(a.minIncrement);
    const input = el('input', { id: 'bid-amount', name: 'amount', type: 'number', min: String(min), step: '0.01', required: true });
    const typed = refs.amount ? Number(refs.amount.value) : NaN;
    input.value = String(Number.isFinite(typed) && typed >= min ? typed : min);
    refs.amount = input;

    const quick = el('div', { class: 'quick-bids' }, [0, 2, 5].map((times) => {
      const amount = min + step * times;
      return el('button', { class: 'btn btn-secondary', type: 'button', text: money(amount),
        onclick: () => { input.value = String(amount); } });
    }));

    const submit = el('button', { class: 'btn btn-accent btn-block', type: 'submit', text: 'Place bid' });
    return el('form', { onsubmit: (event) => placeBid(event, submit) },
      el('div', { class: 'field' },
        el('label', { for: 'bid-amount', text: 'Your bid (minimum ' + money(min) + ')' }),
        input),
      quick,
      submit);
  }

  function bidBox() {
    const a = state.auction;
    const leadingText = a.highestBidder ? (state.leading ? 'You' : a.highestBidder) : 'No bids yet';
    const countdownTarget = a.status === 'SCHEDULED' && Date.now() < new Date(a.startsAt).getTime() ? a.startsAt : a.endsAt;
    const finished = a.status === 'ENDED' || a.status === 'CANCELLED';

    refs.countdown = el('div', { class: 'value countdown', 'data-target': finished ? null : countdownTarget,
      text: finished ? label(a.status) : timeLeft(countdownTarget) });

    return el('div', { class: 'card panel bid-box' },
      el('div', { class: 'toolbar' },
        statusBadge(a.status),
        el('span', { class: 'live-dot' + (state.live ? ' on' : ''), text: state.live ? 'Live' : 'Connecting...' })),
      el('h1', { text: a.title }),
      el('div', { class: 'muted small' }, 'Sold by ', el('strong', { text: a.sellerUsername }), ' · ' + a.city),
      el('div', { class: 'muted small', style: null, text: a.currentPrice ? 'Current bid' : 'Starting price' }),
      el('div', { class: 'big-price', text: money(a.currentPrice || a.startingPrice) }),
      el('div', { class: 'stats' },
        el('div', { class: 'stat' }, el('div', { class: 'value', text: String(a.bidCount) }), el('div', { class: 'label', text: 'Bids' })),
        el('div', { class: 'stat' }, refs.countdown,
          el('div', { class: 'label', text: a.status === 'SCHEDULED' && countdownTarget === a.startsAt ? 'Starts in' : 'Time left' })),
        el('div', { class: 'stat' }, el('div', { class: 'value', text: leadingText }), el('div', { class: 'label', text: 'Highest' }))),
      noticeNode(),
      bidForm(),
      el('p', { class: 'muted small' }, 'Ends ' + when(a.endsAt) + '. A bid in the last 2 minutes extends the auction by 2 minutes.'));
  }

  function historyItem(bid, fresh) {
    return el('li', { class: fresh ? 'fresh' : null, 'data-bid': bid.id },
      el('span', {}, el('strong', { text: state.myIds.has(bid.id) ? 'You' : bid.bidder }), ' ', el('span', { class: 'muted small', text: when(bid.placedAt) })),
      el('strong', { text: money(bid.amount) }));
  }

  function details() {
    const a = state.auction;
    return el('div', { class: 'details' },
      el('h2', { class: 'section-title', text: 'Details' }),
      el('div', { class: 'card panel' },
        el('div', { class: 'stats' },
          el('div', { class: 'stat' }, el('div', { class: 'value', text: label(a.category) }), el('div', { class: 'label', text: 'Category' })),
          el('div', { class: 'stat' }, el('div', { class: 'value', text: label(a.condition) }), el('div', { class: 'label', text: 'Condition' })),
          el('div', { class: 'stat' }, el('div', { class: 'value', text: money(a.minIncrement) }), el('div', { class: 'label', text: 'Min raise' }))),
        el('p', { class: 'description', text: a.description || 'No description provided.' })),
      el('h2', { class: 'section-title', text: 'Bid history' }),
      el('div', { class: 'card panel' },
        refs.history = el('ul', { class: 'history' }, state.bids.map((bid) => historyItem(bid, false))),
        refs.noBids = el('p', { class: 'muted' + (state.bids.length ? ' hidden' : ''), text: 'Be the first to bid.' })));
  }

  function render() {
    document.title = state.auction.title + ' - Bidda';
    refs.gallery = gallery();
    refs.box = bidBox();
    root.replaceChildren(el('div', { class: 'auction-page' }, refs.gallery, refs.box, details()));
  }

  function rerenderBox() {
    const box = bidBox();
    refs.box.replaceWith(box);
    refs.box = box;
  }

  function setNotice(kind, text) {
    state.notice = kind ? { kind, text } : null;
  }

  async function placeBid(event, button) {
    event.preventDefault();
    const amount = Number(refs.amount.value);
    button.disabled = true;
    state.pendingAmount = amount;
    try {
      const result = await api('/api/v1/auctions/' + id + '/bids', { method: 'POST', body: { amount } });
      state.myIds.add(result.bid.id);
      state.leading = true;
      state.myHighest = result.bid.amount;
      applyBid(result.bid, {
        currentPrice: result.currentPrice, nextMinimumBid: result.nextMinimumBid,
        bidCount: result.bidCount, endsAt: result.endsAt
      });
      setNotice('success', 'You are the highest bidder at ' + money(result.bid.amount) + '.');
      refs.amount = null;
      rerenderBox();
      toast('Bid placed: ' + money(result.bid.amount));
    } catch (error) {
      setNotice('danger', error.message);
      rerenderBox();
    } finally {
      state.pendingAmount = null;
    }
  }

  function applyBid(bid, fields) {
    Object.assign(state.auction, fields, { status: 'ACTIVE' });
    if (bid && !state.bids.some((existing) => existing.id === bid.id)) {
      state.bids.unshift(bid);
      refs.history.prepend(historyItem(bid, true));
      refs.noBids.classList.add('hidden');
    }
  }

  function onUpdate(update) {
    if (update.auctionId !== id) return;
    const fields = {
      status: update.status, currentPrice: update.currentPrice, nextMinimumBid: update.nextMinimumBid,
      highestBidder: update.highestBidder, bidCount: update.bidCount, endsAt: update.endsAt
    };

    if (update.type === 'BID_PLACED') {
      const mine = state.myIds.has(update.bid.id)
        || (state.pendingAmount !== null && Number(update.bid.amount) === state.pendingAmount);
      applyBid(update.bid, fields);
      if (!mine && state.leading) {
        state.leading = false;
        setNotice('danger', "You've been outbid! The new highest bid is " + money(update.currentPrice) + '.');
        toast("You've been outbid");
      } else if (!mine) {
        setNotice(null);
      }
    } else {
      Object.assign(state.auction, fields);
      if (update.type === 'AUCTION_ENDED') setNotice(null);
    }
    rerenderBox();
  }

  function onStatus(connected, reconnected) {
    state.live = connected;
    if (reconnected) {
      load();
      return;
    }
    if (state.auction) rerenderBox();
  }

  function tick() {
    if (!state.auction || !refs.countdown || !refs.countdown.dataset.target) return;
    const target = refs.countdown.dataset.target;
    refs.countdown.textContent = timeLeft(target);
    const msLeft = new Date(target).getTime() - Date.now();
    refs.countdown.classList.toggle('urgent', msLeft < 120000);
    if (msLeft <= 0 && !state.reloading) {
      state.reloading = true;
      setTimeout(() => { state.reloading = false; load(); }, 6000);
      rerenderBox();
    }
  }

  async function loadMyState() {
    if (!token()) return;
    try {
      const page = await api('/api/v1/me/bids?size=100');
      const mine = page.content.find((entry) => entry.auction.id === id);
      if (mine) {
        state.leading = mine.state === 'WINNING' || mine.state === 'WON';
        state.myHighest = mine.myHighestBid;
        if (mine.state === 'OUTBID') setNotice('danger', 'You have been outbid. Your highest bid was ' + money(mine.myHighestBid) + '.');
        if (mine.state === 'WINNING') setNotice('success', 'You are the highest bidder.');
      }
    } catch (e) {
      console.warn('Could not load your bids', e);
    }
  }

  async function load() {
    try {
      const [auction, bids] = await Promise.all([
        api('/api/v1/auctions/' + id),
        api('/api/v1/auctions/' + id + '/bids?size=50')
      ]);
      state.auction = auction;
      state.bids = bids.content;
      await loadMyState();
      render();
    } catch (error) {
      root.replaceChildren(el('div', { class: 'empty' },
        el('p', { text: error.status === 404 ? 'This auction does not exist.' : error.message }),
        el('a', { class: 'btn', href: '/index.html', text: 'Browse auctions' })));
    }
  }

  if (!Number.isInteger(id) || id <= 0) {
    root.replaceChildren(el('div', { class: 'empty', text: 'No auction selected.' }));
    return;
  }

  load().then(() => {
    if (state.auction) BiddaLive.watchAuction(id, { onUpdate, onStatus });
  });
  setInterval(tick, 1000);
})();
