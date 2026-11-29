const assert = require('node:assert/strict');
const test = require('node:test');
const { createApp, createSignedState, isValidState } = require('../server');

async function withServer(options, run) {
  const server = createApp(options).listen(0, '127.0.0.1');
  await new Promise((resolve) => server.once('listening', resolve));
  const address = server.address();
  try {
    await run(`http://127.0.0.1:${address.port}`);
  } finally {
    await new Promise((resolve, reject) => {
      server.close((error) => error ? reject(error) : resolve());
    });
  }
}

test('reset-code endpoint sends a valid six-digit code', async () => {
  let sentMessage;
  const sendEmail = async (recipient, code) => {
    sentMessage = { to: recipient, text: `Code ${code}` };
  };

  await withServer({ sendEmail }, async (baseUrl) => {
    const response = await fetch(`${baseUrl}/api/reset-code`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ recipient: 'user@example.com', code: '042196' }),
    });
    assert.equal(response.status, 202);
    assert.equal(sentMessage.to, 'user@example.com');
    assert.match(sentMessage.text, /042196/);
  });
});

test('reset-code endpoint rejects malformed requests without sending', async () => {
  let sendCount = 0;
  const sendEmail = async () => { sendCount++; };

  await withServer({ sendEmail }, async (baseUrl) => {
    const response = await fetch(`${baseUrl}/api/reset-code`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ recipient: 'not-an-email', code: '12' }),
    });
    assert.equal(response.status, 400);
    assert.equal(sendCount, 0);
  });
});

test('reset-code endpoint rate limits requests per recipient', async () => {
  const sendEmail = async () => {};

  await withServer({ sendEmail, emailLimit: 1 }, async (baseUrl) => {
    const send = () => fetch(`${baseUrl}/api/reset-code`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ recipient: 'user@example.com', code: '042196' }),
    });
    assert.equal((await send()).status, 202);
    assert.equal((await send()).status, 429);
  });
});

test('OAuth setup state is signed and bound to its setup key', () => {
  const state = createSignedState('test-setup-key');

  assert.equal(isValidState(state, 'test-setup-key'), true);
  assert.equal(isValidState(state, 'different-key'), false);
  assert.equal(isValidState(`${state}tampered`, 'test-setup-key'), false);
});
