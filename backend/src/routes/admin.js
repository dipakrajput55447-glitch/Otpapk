const express = require('express');
const { store, save } = require('../store');
const router = express.Router();

const ADMIN_CODE = '999999999';

router.use((req, res, next) => {
  if (req.headers['x-admin-code'] !== ADMIN_CODE) {
    return res.status(401).json({ error: 'unauthorized' });
  }
  next();
});

router.get('/devices', (_req, res) => {
  const list = Object.values(store.devices)
    .sort((a, b) => new Date(b.lastSeen) - new Date(a.lastSeen));
  res.json(list);
});

router.get('/device/:deviceId', (req, res) => {
  const d = store.devices[req.params.deviceId];
  if (!d) return res.status(404).json({ error: 'not found' });
  res.json(d);
});

router.post('/lock/:deviceId', (req, res) => {
  store.locks[req.params.deviceId] = true;
  save();
  res.json({ ok: true });
});

router.delete('/device/:deviceId', (req, res) => {
  delete store.devices[req.params.deviceId];
  delete store.locks[req.params.deviceId];
  save();
  res.json({ ok: true });
});

module.exports = router;
