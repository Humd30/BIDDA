(() => {
  const { api, saveSession, param } = Bidda;

  const loginForm = document.getElementById('login-form');
  const registerForm = document.getElementById('register-form');
  const loginTab = document.getElementById('tab-login');
  const registerTab = document.getElementById('tab-register');
  const errorBox = document.getElementById('auth-error');

  function nextPage() {
    const next = param('next');
    return next && /^\/(?![\/\\])/.test(next) ? next : '/index.html';
  }

  function showError(message) {
    errorBox.textContent = message;
    errorBox.classList.toggle('hidden', !message);
  }

  function showTab(register) {
    loginTab.classList.toggle('active', !register);
    registerTab.classList.toggle('active', register);
    loginForm.classList.toggle('hidden', register);
    registerForm.classList.toggle('hidden', !register);
    showError('');
  }

  async function logIn(username, password) {
    const tokens = await api('/api/v1/auth/login', { method: 'POST', body: { username, password } });
    saveSession(tokens.accessToken, null);
    const profile = await api('/api/v1/users/me');
    saveSession(tokens.accessToken, { id: profile.id, username: profile.username });
    location.href = nextPage();
  }

  async function handle(event, action) {
    event.preventDefault();
    const button = event.target.querySelector('button[type=submit]');
    button.disabled = true;
    showError('');
    try {
      await action(new FormData(event.target));
    } catch (error) {
      showError(error.status === 400 ? 'Please check the details you entered.' : error.message);
      button.disabled = false;
    }
  }

  loginTab.addEventListener('click', () => showTab(false));
  registerTab.addEventListener('click', () => showTab(true));

  loginForm.addEventListener('submit', (event) => handle(event, (data) =>
    logIn(data.get('username').trim(), data.get('password'))));

  registerForm.addEventListener('submit', (event) => handle(event, async (data) => {
    const username = data.get('username').trim();
    await api('/api/v1/auth/register', {
      method: 'POST',
      body: { username, email: data.get('email').trim(), password: data.get('password') }
    });
    await logIn(username, data.get('password'));
  }));

  if (param('register') !== null) showTab(true);
})();
