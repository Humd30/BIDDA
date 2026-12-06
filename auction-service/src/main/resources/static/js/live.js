const BiddaLive = (() => {
  const NULL = '\u0000';

  function frame(command, headers = {}) {
    const lines = [command, ...Object.entries(headers).map(([key, value]) => key + ':' + value)];
    return lines.join('\n') + '\n\n' + NULL;
  }

  function parse(raw) {
    const text = raw.replace(/^\n+/, '');
    if (!text) return null;
    const split = text.indexOf('\n\n');
    const head = split === -1 ? text : text.slice(0, split);
    const body = split === -1 ? '' : text.slice(split + 2);
    return { command: head.split('\n')[0], body };
  }

  function watchAuction(auctionId, { onUpdate, onStatus }) {
    let socket;
    let stopped = false;
    let attempts = 0;

    function open() {
      const protocol = location.protocol === 'https:' ? 'wss:' : 'ws:';
      socket = new WebSocket(protocol + '//' + location.host + '/ws');

      socket.onopen = () => {
        socket.send(frame('CONNECT', { 'accept-version': '1.2', 'heart-beat': '0,0', host: location.hostname }));
      };

      socket.onmessage = (event) => {
        for (const raw of String(event.data).split(NULL)) {
          const message = parse(raw);
          if (!message) continue;
          if (message.command === 'CONNECTED') {
            const reconnected = attempts > 0;
            attempts = 0;
            socket.send(frame('SUBSCRIBE', { id: 'auction-' + auctionId, destination: '/topic/auctions/' + auctionId }));
            onStatus(true, reconnected);
          } else if (message.command === 'MESSAGE') {
            try { onUpdate(JSON.parse(message.body)); } catch (e) { console.warn('Bad live update', e); }
          } else if (message.command === 'ERROR') {
            console.warn('Live connection error', message.body);
          }
        }
      };

      socket.onclose = () => {
        onStatus(false, false);
        if (stopped) return;
        attempts++;
        setTimeout(open, Math.min(30000, 1000 * 2 ** Math.min(attempts, 5)));
      };
    }

    open();
    return { stop() { stopped = true; if (socket) socket.close(); } };
  }

  return { watchAuction };
})();
