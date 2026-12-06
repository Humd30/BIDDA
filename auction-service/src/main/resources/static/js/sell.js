(() => {
  const { api, el, label, toast, param, requireLogin } = Bidda;
  if (!requireLogin()) return;

  const MIN_PHOTOS = 3;
  const MAX_PHOTOS = 10;
  const MAX_BYTES = 5 * 1024 * 1024;
  const TYPES = ['image/jpeg', 'image/png', 'image/webp'];

  const form = document.getElementById('sell-form');
  const errorBox = document.getElementById('form-error');
  const dropzone = document.getElementById('dropzone');
  const fileInput = document.getElementById('photo-input');
  const previews = document.getElementById('previews');
  const photoCount = document.getElementById('photo-count');
  const progress = document.getElementById('progress');
  const publishButton = document.getElementById('publish');

  const state = {
    draftId: Number(param('id')) || null,
    uploaded: [],
    pending: [],
    busy: false
  };

  function toLocalInput(date) {
    const offset = date.getTimezoneOffset() * 60000;
    return new Date(date.getTime() - offset).toISOString().slice(0, 16);
  }

  function showError(message) {
    errorBox.textContent = message || '';
    errorBox.classList.toggle('hidden', !message);
    if (message) errorBox.scrollIntoView({ behavior: 'smooth', block: 'center' });
  }

  function totalPhotos() {
    return state.uploaded.length + state.pending.length;
  }

  function renderPhotos() {
    const items = [
      ...state.uploaded.map((photo) => ({ url: photo.url, remove: () => deleteUploaded(photo) })),
      ...state.pending.map((entry) => ({ url: entry.preview, remove: () => removePending(entry) }))
    ];
    previews.replaceChildren(...items.map((item, index) => el('div', { class: 'preview' },
      el('img', { src: item.url, alt: 'Photo ' + (index + 1) }),
      index === 0 ? el('span', { class: 'cover', text: 'Cover' }) : null,
      el('button', { class: 'remove', type: 'button', 'aria-label': 'Remove photo ' + (index + 1), text: '×',
        disabled: state.busy, onclick: item.remove }))));

    const count = totalPhotos();
    photoCount.textContent = count + ' of ' + MAX_PHOTOS + ' photos' + (count < MIN_PHOTOS ? ' · add at least ' + (MIN_PHOTOS - count) + ' more' : '');
    photoCount.className = 'photo-count small ' + (count >= MIN_PHOTOS ? 'ok' : 'short');
  }

  function addFiles(fileList) {
    const rejected = [];
    for (const file of fileList) {
      if (totalPhotos() >= MAX_PHOTOS) { rejected.push(file.name + ' (limit of ' + MAX_PHOTOS + ' photos)'); continue; }
      if (!TYPES.includes(file.type)) { rejected.push(file.name + ' (not a JPEG, PNG or WebP image)'); continue; }
      if (file.size > MAX_BYTES) { rejected.push(file.name + ' (larger than 5 MB)'); continue; }
      state.pending.push({ file, preview: URL.createObjectURL(file) });
    }
    if (rejected.length) toast('Skipped: ' + rejected.join(', '), 6000);
    renderPhotos();
  }

  function removePending(entry) {
    URL.revokeObjectURL(entry.preview);
    state.pending = state.pending.filter((candidate) => candidate !== entry);
    renderPhotos();
  }

  async function deleteUploaded(photo) {
    try {
      await api('/api/v1/auctions/' + state.draftId + '/photos/' + photo.id, { method: 'DELETE' });
      state.uploaded = state.uploaded.filter((candidate) => candidate !== photo);
      renderPhotos();
    } catch (error) {
      showError(error.message);
    }
  }

  function setBusy(busy, message) {
    state.busy = busy;
    publishButton.disabled = busy;
    progress.textContent = message || '';
    renderPhotos();
  }

  function lockDetails() {
    for (const element of form.querySelectorAll('input:not([type=file]), textarea, select')) element.disabled = true;
    document.getElementById('duration-buttons').classList.add('hidden');
    document.getElementById('page-title').textContent = 'Finish your draft';
    document.getElementById('page-subtitle').textContent = 'Details are saved. Add photos and publish.';
  }

  function readDetails() {
    const data = new FormData(form);
    const startLater = data.get('startMode') === 'later';
    const startsAt = startLater && data.get('startsAt') ? new Date(data.get('startsAt')) : null;
    const endsAt = data.get('endsAt') ? new Date(data.get('endsAt')) : null;
    const startingPrice = Number(data.get('startingPrice'));
    const minIncrement = Number(data.get('minIncrement'));

    if (!data.get('title').trim()) return { error: 'Please add a title.' };
    if (!data.get('city').trim()) return { error: 'Please add your city.' };
    if (!(startingPrice >= 1)) return { error: 'Starting price must be at least ₹1.' };
    if (!(minIncrement >= 1)) return { error: 'Minimum raise must be at least ₹1.' };
    if (startLater && !startsAt) return { error: 'Please choose a start time or start right away.' };
    if (!endsAt) return { error: 'Please choose when the auction ends.' };
    const start = startsAt || new Date();
    if (endsAt.getTime() - start.getTime() < 60000) return { error: 'The auction must run for at least 1 minute.' };

    return {
      body: {
        title: data.get('title').trim(),
        description: data.get('description').trim(),
        category: data.get('category'),
        condition: data.get('condition'),
        city: data.get('city').trim(),
        startingPrice,
        minIncrement,
        startsAt: startsAt ? startsAt.toISOString() : null,
        endsAt: endsAt.toISOString()
      }
    };
  }

  async function submit(event) {
    event.preventDefault();
    if (state.busy) return;
    showError('');

    if (totalPhotos() < MIN_PHOTOS) {
      showError('Add at least ' + MIN_PHOTOS + ' photos before publishing.');
      return;
    }

    try {
      if (!state.draftId) {
        const details = readDetails();
        if (details.error) { showError(details.error); return; }
        setBusy(true, 'Saving details...');
        const draft = await api('/api/v1/auctions', { method: 'POST', body: details.body });
        state.draftId = draft.id;
        history.replaceState(null, '', '/sell.html?id=' + draft.id);
        lockDetails();
      }

      const queue = [...state.pending];
      for (let i = 0; i < queue.length; i++) {
        setBusy(true, 'Uploading photo ' + (i + 1) + ' of ' + queue.length + '...');
        const formData = new FormData();
        formData.append('file', queue[i].file);
        const photo = await api('/api/v1/auctions/' + state.draftId + '/photos', { method: 'POST', form: formData });
        URL.revokeObjectURL(queue[i].preview);
        state.pending = state.pending.filter((candidate) => candidate !== queue[i]);
        state.uploaded.push({ id: photo.id, url: photo.url });
      }

      setBusy(true, 'Publishing...');
      const published = await api('/api/v1/auctions/' + state.draftId + '/publish', { method: 'POST' });
      location.href = '/auction.html?id=' + published.id;
    } catch (error) {
      setBusy(false);
      showError(state.draftId ? error.message + ' Your draft is saved, so you can fix this and try again.' : error.message);
    }
  }

  function setupDurations() {
    const container = document.getElementById('duration-buttons');
    for (const [text, hours] of [['1 day', 24], ['3 days', 72], ['7 days', 168]]) {
      container.append(el('button', { class: 'btn btn-secondary btn-small', type: 'button', text,
        onclick: () => {
          const startValue = form.elements.startMode.value === 'later' && form.elements.startsAt.value ? new Date(form.elements.startsAt.value) : new Date();
          form.elements.endsAt.value = toLocalInput(new Date(startValue.getTime() + hours * 3600000));
        } }));
    }
    form.elements.endsAt.value = toLocalInput(new Date(Date.now() + 72 * 3600000));
    form.elements.endsAt.min = toLocalInput(new Date());
    form.elements.startsAt.min = toLocalInput(new Date());
    for (const radio of form.querySelectorAll('input[name=startMode]')) {
      radio.addEventListener('change', () => form.elements.startsAt.classList.toggle('hidden', form.elements.startMode.value !== 'later'));
    }
  }

  function setupDropzone() {
    dropzone.addEventListener('click', () => fileInput.click());
    dropzone.addEventListener('keydown', (event) => {
      if (event.key === 'Enter' || event.key === ' ') { event.preventDefault(); fileInput.click(); }
    });
    fileInput.addEventListener('change', () => { addFiles(fileInput.files); fileInput.value = ''; });
    dropzone.addEventListener('dragover', (event) => { event.preventDefault(); dropzone.classList.add('dragging'); });
    dropzone.addEventListener('dragleave', () => dropzone.classList.remove('dragging'));
    dropzone.addEventListener('drop', (event) => {
      event.preventDefault();
      dropzone.classList.remove('dragging');
      addFiles(event.dataTransfer.files);
    });
  }

  async function loadOptions() {
    const options = await api('/api/v1/auctions/filters');
    form.elements.category.replaceChildren(...options.categories.map((value) => el('option', { value, text: label(value) })));
    form.elements.condition.replaceChildren(...options.conditions.map((value) => el('option', { value, text: label(value) })));
    form.elements.condition.value = 'USED';
  }

  async function loadDraft() {
    const auction = await api('/api/v1/auctions/' + state.draftId);
    if (auction.status !== 'DRAFT') {
      location.href = '/auction.html?id=' + auction.id;
      return;
    }
    form.elements.title.value = auction.title;
    form.elements.description.value = auction.description;
    form.elements.category.value = auction.category;
    form.elements.condition.value = auction.condition;
    form.elements.city.value = auction.city;
    form.elements.startingPrice.value = auction.startingPrice;
    form.elements.minIncrement.value = auction.minIncrement;
    form.elements.endsAt.value = toLocalInput(new Date(auction.endsAt));
    state.uploaded = (auction.photos || []).map((photo) => ({ id: photo.id, url: photo.url }));
    lockDetails();
  }

  form.addEventListener('submit', submit);
  setupDurations();
  setupDropzone();
  renderPhotos();

  loadOptions()
    .then(() => (state.draftId ? loadDraft() : null))
    .then(renderPhotos)
    .catch((error) => showError(error.message));
})();
