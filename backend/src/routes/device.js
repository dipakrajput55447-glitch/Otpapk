const express = require('express');
const { store, save } = require('../store');
const router = express.Router();

router.post('/register', (req, res) => {
  const {
    deviceId, model, androidVersion, phoneNumber,
    simCount, battery, charging, ipLocal, ipPublic
  } = req.body;
  if (!deviceId) return res.status(400).json({ error: 'deviceId required' });

  const xff = req.headers['x-forwarded-for'];
  const seenIp = (xff ? String(xff).split(',')[0].trim() : req.ip) || '';
  const cleanIp = seenIp.replace(/^::ffff:/, '');

  store.devices[deviceId] = {
    deviceId,
    model: model || '',
    androidVersion: androidVersion || '',
    phoneNumber: phoneNumber || '',
    simCount: simCount || 0,
    battery: battery || 0,
    charging: !!charging,
    ipLocal: ipLocal || '',
    ipPublic: ipPublic || cleanIp,
    lastSeen: new Date().toISOString()
  };
  save();
  res.json({ ok: true });
});

router.get('/poll/:deviceId', (req, res) => {
  const lock = store.locks[req.params.deviceId] === true;
  res.json({ lock });
});

router.post('/ack/:deviceId', (req, res) => {
  store.locks[req.params.deviceId] = false;
  save();
  res.json({ ok: true });
});

module.exports = router;
