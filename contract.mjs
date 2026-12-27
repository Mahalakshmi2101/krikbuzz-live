import test from 'node:test';
import assert from 'node:assert/strict';

const BASE = process.env.BASE ?? 'https://krikbuzz-live-lg7s.onrender.com';

async function call(path, { method = 'GET', body, token } = {}) {
  const headers = {};
  if (body) headers['Content-Type'] = 'application/json';
  if (token) headers.Authorization = `Bearer ${token}`;
  const res = await fetch(`${BASE}/api${path}`,
    { method, headers, body: body && JSON.stringify(body) });
  const data = await res.json().catch(() => null);
  return { status: res.status, data };
}

test('API contract', async (t) => {
  const user = { email: `c${Date.now()}@x.com`, password: 'password123', name: 'Contract' };
  let token;

  await t.test('health', async () => {
    const r = await call('/health');
    assert.equal(r.status, 200);
    assert.equal(r.data.status, 'ok');
  });
  await t.test('signup and login return a FAN token', async () => {
    assert.ok((await call('/auth/signup', { method: 'POST', body: user })).status < 300);
    const r = await call('/auth/login', { method: 'POST', body: user });
    assert.equal(r.status, 200);
    assert.equal(r.data.user.role, 'FAN');
    token = r.data.token;
    assert.ok(token);
  });
  await t.test('matches and balls', async () => {
    const m = await call('/matches');
    assert.ok(m.data.some(x => x.id === 'demo'));
    const b = await call('/matches/demo/balls?since=0');
    assert.ok(Array.isArray(b.data.balls));
  });
  await t.test('fan cannot simulate', async () => {
    const r = await call('/matches/demo/simulate', { method: 'POST', token });
    assert.equal(r.status, 403);
  });
  await t.test('duplicate prediction is refused', async () => {
    const s = (await call('/matches/demo/score')).data;
    const body = { innings: s.innings, over: Math.floor(Number(s.overs)) + 1, bucket: '6-10' };
    const opts = { method: 'POST', body, token };
    assert.equal((await call('/matches/demo/predictions', opts)).status, 200);
    assert.equal((await call('/matches/demo/predictions', opts)).status, 409);
  });
  await t.test('listed insult is blocked', async () => {
    const r = await call('/matches/demo/chat', { method: 'POST', body: { text: 'you idiot' }, token });
    assert.equal(r.status, 422);
  });
  await t.test('ask refuses predictions', async () => {
    const r = await call('/matches/demo/ask', { method: 'POST', body: { question: 'who will win?' }, token });
    assert.match(r.data.answer, /can't answer/);
  });
});
