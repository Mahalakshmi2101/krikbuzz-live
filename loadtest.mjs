const host = process.argv[2] ?? 'localhost:8080';
const s = host.startsWith('localhost') ? '' : 's';
const { balls } = await (await fetch(`http${s}://${host}/api/matches/demo/balls?since=0`)).json();
const latest = balls.at(-1)?.seq ?? 0;
const since = Math.max(0, latest - 5);
const last = Array(50).fill(since);
const times = new Map();
let errors = 0;

for (let i = 0; i < 50; i++) {
  const ws = new WebSocket(`ws${s}://${host}/ws?matchId=demo&since=${since}`);
  ws.onerror = () => errors++;
  ws.onmessage = (e) => {
       const { seq, type } = JSON.parse(e.data);
    if (type !== 'ball') return;
    if (seq !== last[i] + 1) errors++;
    last[i] = seq;
    if (seq > latest + 1) times.set(seq, [...(times.get(seq) ?? []), Date.now()]);
  };
}

setTimeout(() => {
  const spreads = [...times.values()].filter(t => t.length === 50)
    .map(t => Math.max(...t) - Math.min(...t));
  console.log({ errors, ballsMeasured: spreads.length, worstSpreadMs: Math.max(...spreads) });
    console.log('each ball:', spreads.join(', '));
  process.exit(0);
}, 20000);