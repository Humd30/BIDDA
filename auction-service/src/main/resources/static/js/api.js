const Bidda = (() => {
  const TOKEN_KEY = 'bidda.token';
  const USER_KEY = 'bidda.user';

  class ApiError extends Error {
    constructor(status, message) {
      super(message);
      this.status = status;
    }
  }

  function read(key) {
    try { return localStorage.getItem(key); } catch { return null; }
  }

  function write(key, value) {
    try {
      if (value === null) localStorage.removeItem(key); else localStorage.setItem(key, value);
    } catch { /* storage unavailable */ }
  }

  function token() { return read(TOKEN_KEY); }

  function currentUser() {
    try { return JSON.parse(read(USER_KEY)); } catch { return null; }
  }

  function saveSession(accessToken, user) {
    write(TOKEN_KEY, accessToken);
    write(USER_KEY, JSON.stringify(user));
  }

  function clearSession() {
    write(TOKEN_KEY, null);
    write(USER_KEY, null);
  }

  function loginUrl() {
    return '/login.html?next=' + encodeURIComponent(location.pathname + location.search);
  }

  function requireLogin() {
    if (!token()) {
      location.href = loginUrl();
      return false;
    }
    return true;
  }

  async function api(path, { method = 'GET', body, form, retried = false } = {}) {
    const headers = { Accept: 'application/json' };
    const sentToken = token();
    if (sentToken) headers.Authorization = 'Bearer ' + sentToken;
    let payload;
    if (form) {
      payload = form;
    } else if (body !== undefined) {
      headers['Content-Type'] = 'application/json';
      payload = JSON.stringify(body);
    }

    const response = await fetch(path, { method, headers, body: payload });

    if (response.status === 401 && sentToken) {
      clearSession();
      if (method === 'GET' && !retried) return api(path, { method, body, form, retried: true });
      location.href = loginUrl();
      throw new ApiError(401, 'Please log in again');
    }
    if (response.status === 204) return null;

    const isJson = (response.headers.get('Content-Type') || '').includes('json');
    const data = isJson ? await response.json() : null;
    if (!response.ok) {
      const message = (data && (data.detail || data.title)) || 'Something went wrong (' + response.status + ')';
      throw new ApiError(response.status, message);
    }
    return data;
  }

  function el(tag, attrs = {}, ...children) {
    const node = document.createElement(tag);
    for (const [key, value] of Object.entries(attrs)) {
      if (value === null || value === undefined || value === false) continue;
      if (key === 'class') node.className = value;
      else if (key === 'text') node.textContent = value;
      else if (key.startsWith('on') && typeof value === 'function') node.addEventListener(key.slice(2), value);
      else node.setAttribute(key, value === true ? '' : value);
    }
    for (const child of children.flat()) {
      if (child === null || child === undefined || child === false) continue;
      node.append(child instanceof Node ? child : document.createTextNode(String(child)));
    }
    return node;
  }

  const rupees = new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR', maximumFractionDigits: 0 });
  const rupeesWithPaise = new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR', minimumFractionDigits: 2 });
  const dateTime = new Intl.DateTimeFormat('en-IN', {
    timeZone: 'Asia/Kolkata', day: 'numeric', month: 'short', hour: 'numeric', minute: '2-digit'
  });

  function money(value) {
    if (value === null || value === undefined) return '-';
    const amount = Number(value);
    return Number.isInteger(amount) ? rupees.format(amount) : rupeesWithPaise.format(amount);
  }

  function when(iso) {
    return iso ? dateTime.format(new Date(iso)) + ' IST' : '-';
  }

  function timeLeft(iso) {
    const ms = new Date(iso).getTime() - Date.now();
    if (ms <= 0) return 'Ended';
    const s = Math.floor(ms / 1000);
    const d = Math.floor(s / 86400);
    const h = Math.floor((s % 86400) / 3600);
    const m = Math.floor((s % 3600) / 60);
    const sec = s % 60;
    if (d > 0) return d + 'd ' + h + 'h';
    if (h > 0) return h + 'h ' + m + 'm';
    return m + 'm ' + String(sec).padStart(2, '0') + 's';
  }

  function label(value) {
    if (!value) return '';
    const text = value.toLowerCase().replaceAll('_', ' ');
    return text.charAt(0).toUpperCase() + text.slice(1);
  }

  const STATUS_LABELS = { ACTIVE: 'Live', SCHEDULED: 'Upcoming', ENDED: 'Ended', CANCELLED: 'Cancelled', DRAFT: 'Draft' };

  function statusBadge(status) {
    const css = { ACTIVE: 'live', SCHEDULED: 'scheduled', ENDED: 'ended', CANCELLED: 'cancelled', DRAFT: 'scheduled' }[status];
    return el('span', { class: 'badge badge-' + css, text: STATUS_LABELS[status] || status });
  }

  function photoOrPlaceholder(auction, className = 'thumb') {
    const url = auction.photoUrls && auction.photoUrls[0];
    return el('div', { class: className },
      url ? el('img', { src: url, alt: auction.title, loading: 'lazy' }) : label(auction.category));
  }

  function toast(message, ms = 3500) {
    const node = el('div', { class: 'toast', role: 'status', text: message });
    document.body.append(node);
    setTimeout(() => node.remove(), ms);
  }

  function param(name) {
    return new URLSearchParams(location.search).get(name);
  }

  return {
    ApiError, api, token, currentUser, saveSession, clearSession, requireLogin, loginUrl,
    el, money, when, timeLeft, label, statusBadge, photoOrPlaceholder, toast, param
  };
})();
