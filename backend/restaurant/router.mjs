import express from 'express';
import { ApiError } from './store.mjs';

// authenticate(req) must verify credentials server-side and return {accountId, role}.
// Never use an accountId or role supplied in a request body.
export function createRestaurantRouter({ store, authenticate }) {
  const router = express.Router();
  router.use(express.json({ limit: '32kb' }));
  const endpoint = handler => async (req, res, next) => {
    try {
      const principal = await authenticate(req);
      if (!principal?.accountId) throw new ApiError(401, 'UNAUTHORIZED');
      res.set('Cache-Control', 'no-store');
      res.json(await handler(req, principal));
    } catch (e) { next(e); }
  };
  router.get('/search', endpoint((req, p) => store.search(p, req.query.q ?? '', req.query.kind ?? 'RESTAURANT', Number(req.query.offset ?? 0), Number(req.query.limit ?? 12))));
  router.get('/restaurants/mine', endpoint((req, p) => store.mine(p)));
  router.get('/restaurants/:id/menu', endpoint((req, p) => store.menu(p, req.params.id)));
  router.put('/restaurants/:id', endpoint((req, p) => store.updateRestaurant(p, req.params.id, req.body)));
  router.post('/restaurants/:id/foods', endpoint((req, p) => store.addFood(p, req.params.id, req.body)));
  router.put('/restaurants/:id/foods/:foodId', endpoint((req, p) => store.updateFood(p, req.params.id, req.params.foodId, req.body)));
  router.delete('/restaurants/:id/foods/:foodId', endpoint((req, p) => store.removeFood(p, req.params.id, req.params.foodId)));
  router.get('/cart', endpoint((req, p) => store.cart(p)));
  router.put('/cart/items/:foodId', endpoint((req, p) => store.setQuantity(p, req.params.foodId, req.body?.quantity)));
  router.use((err, req, res, next) => {
    if (res.headersSent) return next(err);
    if (err instanceof ApiError) return res.status(err.status).json({ code: err.code });
    if (err.type === 'entity.parse.failed') return res.status(400).json({ code: 'INVALID_INPUT' });
    if (err.type === 'entity.too.large') return res.status(413).json({ code: 'INVALID_INPUT' });
    console.error('Restaurant API error:', err.message);
    return res.status(500).json({ code: 'SERVER_ERROR' });
  });
  return router;
}
