import express from 'express';
import { WalletError } from './wallet-store.mjs';

// authenticate(req) must return { accountId, role } from the bearer token.
// Account and role in the body or query are never trusted.
export function createWalletRouter({ store, authenticate }) {
  const router = express.Router();
  router.use(express.json({ limit: '32kb' }));
  const endpoint = handler => async (req, res, next) => {
    try {
      const account = await authenticate(req);
      if (!account?.accountId) throw new WalletError(401, 'UNAUTHORIZED', 'Authentication is required.');
      res.set('Cache-Control', 'no-store');
      res.json(await handler(req, account));
    } catch (error) { next(error); }
  };
  router.get('/wallet', endpoint((req, account) => store.wallet(account)));
  router.get('/wallet/transactions', endpoint((req, account) => store.history(
    account,
    req.query.cursor ?? null,
    Number(req.query.limit ?? 20)
  )));
  router.post('/wallet/top-ups', endpoint((req, account) => store.topUp(account, req.body)));
  router.use((error, req, res, next) => {
    if (res.headersSent) return next(error);
    const body = (code, message) => ({ code, message, serverTime: new Date().toISOString() });
    if (error instanceof WalletError) return res.status(error.status).json(body(error.code, error.clientMessage));
    if (error.type === 'entity.parse.failed' || error.type === 'entity.too.large') {
      return res.status(400).json(body('INVALID_INPUT', 'The request body is invalid.'));
    }
    console.error('Wallet API error:', error.message);
    return res.status(500).json(body('SERVER_ERROR', 'The wallet request failed.'));
  });
  router.use('/wallet', (req, res) => {
    res.status(404).json({ code: 'NOT_FOUND', message: 'Wallet endpoint was not found.', serverTime: new Date().toISOString() });
  });
  return router;
}
