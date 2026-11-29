const crypto = require('node:crypto');
const express = require('express');
const { google } = require('googleapis');

const EMAIL_WINDOW_MS = 60 * 60 * 1000;
const IP_WINDOW_MS = 60 * 60 * 1000;
const MAX_EMAIL_REQUESTS = 3;
const MAX_IP_REQUESTS = 20;
const MAX_GLOBAL_REQUESTS = 100;
const GMAIL_SEND_SCOPE = 'https://www.googleapis.com/auth/gmail.send';

function getRedirectUri(env) {
  const serviceUrl = env.RENDER_EXTERNAL_URL || 'http://localhost:10000';
  return `${serviceUrl.replace(/\/+$/, '')}/oauth/google/callback`;
}

function createOAuthClient(env) {
  if (!env.GOOGLE_CLIENT_ID || !env.GOOGLE_CLIENT_SECRET) {
    throw new Error('Google OAuth client settings are missing.');
  }
  return new google.auth.OAuth2(
    env.GOOGLE_CLIENT_ID,
    env.GOOGLE_CLIENT_SECRET,
    getRedirectUri(env),
  );
}

function createGmailSender(env = process.env) {
  return async (recipient, code) => {
    if (!env.GOOGLE_REFRESH_TOKEN || !env.GMAIL_SENDER) {
      throw new Error('Gmail authorization is not complete.');
    }

    const auth = createOAuthClient(env);
    auth.setCredentials({ refresh_token: env.GOOGLE_REFRESH_TOKEN });
    const gmail = google.gmail({ version: 'v1', auth });
    const message = [
      `From: ${env.GMAIL_SENDER}`,
      `To: ${recipient}`,
      'Subject: Farm Management password reset code',
      'MIME-Version: 1.0',
      'Content-Type: text/plain; charset="UTF-8"',
      '',
      `Your password reset code is ${code}. It expires in 10 minutes. If you did not request this, ignore this email.`,
    ].join('\r\n');
    const raw = Buffer.from(message, 'utf8').toString('base64url');
    await gmail.users.messages.send({
      userId: 'me',
      requestBody: { raw },
    });
  };
}

function createWindowLimiter(maxRequests, windowMs) {
  const requests = new Map();
  const cleanup = setInterval(() => {
    const now = Date.now();
    for (const [key, timestamps] of requests) {
      const recent = timestamps.filter((timestamp) => now - timestamp < windowMs);
      if (recent.length === 0) {
        requests.delete(key);
      } else {
        requests.set(key, recent);
      }
    }
  }, windowMs);
  cleanup.unref();

  return {
    allow(key) {
      const now = Date.now();
      const recent = (requests.get(key) || []).filter((timestamp) => now - timestamp < windowMs);
      if (recent.length >= maxRequests) {
        requests.set(key, recent);
        return false;
      }
      recent.push(now);
      requests.set(key, recent);
      return true;
    },
  };
}

function createSignedState(setupKey) {
  const payload = Buffer.from(JSON.stringify({
    nonce: crypto.randomBytes(16).toString('hex'),
    expiresAt: Date.now() + 5 * 60 * 1000,
  })).toString('base64url');
  const signature = crypto.createHmac('sha256', setupKey).update(payload).digest('base64url');
  return `${payload}.${signature}`;
}

function isValidState(state, setupKey) {
  if (typeof state !== 'string') return false;
  const [payload, signature] = state.split('.');
  if (!payload || !signature) return false;

  const expected = crypto.createHmac('sha256', setupKey).update(payload).digest();
  let actual;
  try {
    actual = Buffer.from(signature, 'base64url');
  } catch {
    return false;
  }
  if (actual.length !== expected.length || !crypto.timingSafeEqual(actual, expected)) return false;

  try {
    const decoded = JSON.parse(Buffer.from(payload, 'base64url').toString('utf8'));
    return typeof decoded.expiresAt === 'number' && Date.now() <= decoded.expiresAt;
  } catch {
    return false;
  }
}

function escapeHtml(value) {
  return value.replace(/[&<>"']/g, (character) => ({
    '&': '&amp;',
    '<': '&lt;',
    '>': '&gt;',
    '"': '&quot;',
    "'": '&#39;',
  })[character]);
}

function createApp({
  sendEmail = createGmailSender(),
  emailLimit = MAX_EMAIL_REQUESTS,
  ipLimit = MAX_IP_REQUESTS,
  globalLimit = MAX_GLOBAL_REQUESTS,
  env = process.env,
} = {}) {
  const emailLimiter = createWindowLimiter(emailLimit, EMAIL_WINDOW_MS);
  const ipLimiter = createWindowLimiter(ipLimit, IP_WINDOW_MS);
  const globalLimiter = createWindowLimiter(globalLimit, EMAIL_WINDOW_MS);
  const app = express();

  app.disable('x-powered-by');
  app.set('trust proxy', 1);
  app.use(express.json({ limit: '2kb' }));
  app.use(express.urlencoded({ extended: false, limit: '2kb' }));

  app.get('/health', (_request, response) => {
    response.status(200).json({ status: 'ok' });
  });

  app.get('/admin/google/authorize', (_request, response) => {
    response.set('Cache-Control', 'no-store');
    response.type('html').send(
      '<!doctype html><html><body><h1>Authorize Gmail sending</h1>'
      + '<form method="post"><label>One-time setup key '
      + '<input name="setupKey" type="password" required autocomplete="current-password"></label>'
      + '<button type="submit">Continue to Google</button></form></body></html>',
    );
  });

  app.post('/admin/google/authorize', (request, response) => {
    const setupKey = env.OAUTH_SETUP_KEY;
    const suppliedKey = typeof request.body?.setupKey === 'string' ? request.body.setupKey : '';
    if (!setupKey || !suppliedKey
      || Buffer.byteLength(setupKey) !== Buffer.byteLength(suppliedKey)
      || !crypto.timingSafeEqual(Buffer.from(setupKey), Buffer.from(suppliedKey))) {
      return response.status(401).send('Authorization failed.');
    }

    try {
      const oauth = createOAuthClient(env);
      const authorizationUrl = oauth.generateAuthUrl({
        access_type: 'offline',
        prompt: 'consent',
        scope: [GMAIL_SEND_SCOPE],
        state: createSignedState(setupKey),
      });
      return response.redirect(303, authorizationUrl);
    } catch (error) {
      console.error('Google OAuth setup is incomplete.', error.message);
      return response.status(503).send('Google OAuth is not configured.');
    }
  });

  app.get('/oauth/google/callback', async (request, response) => {
    response.set('Cache-Control', 'no-store');
    const setupKey = env.OAUTH_SETUP_KEY;
    if (!setupKey || !isValidState(request.query.state, setupKey)) {
      return response.status(400).send('Authorization request is invalid or expired.');
    }
    if (typeof request.query.code !== 'string') {
      return response.status(400).send('Google authorization was not completed.');
    }

    try {
      const oauth = createOAuthClient(env);
      const { tokens } = await oauth.getToken(request.query.code);
      if (!tokens.refresh_token) {
        return response.status(400).send(
          'Google did not return a refresh token. Revoke this app in your Google Account and authorize again.',
        );
      }
      return response.type('html').send(
        '<!doctype html><html><body><h1>Gmail authorization complete</h1>'
        + '<p>Copy this refresh token into Render as GOOGLE_REFRESH_TOKEN, then redeploy. '
        + 'Do not share it or save it in source code.</p><textarea readonly rows="8" cols="90">'
        + escapeHtml(tokens.refresh_token)
        + '</textarea></body></html>',
      );
    } catch (error) {
      console.error('Google OAuth callback failed.', {
        code: error.code,
        status: error.response?.status,
      });
      return response.status(502).send('Google authorization could not be completed.');
    }
  });

  app.post('/api/reset-code', async (request, response) => {
    const recipient = typeof request.body?.recipient === 'string'
      ? request.body.recipient.trim()
      : '';
    const code = typeof request.body?.code === 'string' ? request.body.code : '';
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(recipient) || !/^\d{6}$/.test(code)) {
      return response.status(400).json({ error: 'Invalid request.' });
    }

    const recipientKey = recipient.toLowerCase();
    if (!emailLimiter.allow(recipientKey)
      || !ipLimiter.allow(request.ip)
      || !globalLimiter.allow('all')) {
      return response.status(429).json({ error: 'Too many requests.' });
    }

    try {
      await sendEmail(recipient, code);
      return response.status(202).json({ accepted: true });
    } catch (error) {
      console.error('Password reset email delivery failed.', {
        code: error.code,
        status: error.response?.status,
      });
      return response.status(502).json({ error: 'Email delivery failed.' });
    }
  });

  return app;
}

if (require.main === module) {
  const port = Number(process.env.PORT || 10000);
  try {
    const app = createApp();
    app.listen(port, '0.0.0.0', () => {
      console.log(`Email service listening on port ${port}.`);
    });
  } catch (error) {
    console.error(error.message);
    process.exit(1);
  }
}

module.exports = {
  createApp,
  createGmailSender,
  createSignedState,
  isValidState,
};
