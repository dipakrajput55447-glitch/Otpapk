const express = require('express');
const cors = require('cors');
const path = require('path');
const deviceRoutes = require('./routes/device');
const adminRoutes = require('./routes/admin');

const app = express();
app.use(cors());
app.use(express.json({ limit: '2mb' }));

app.get('/', (_req, res) => res.send('device-panel backend running'));
app.use('/api/device', deviceRoutes);
app.use('/api/admin', adminRoutes);
app.use('/admin', express.static(path.resolve(__dirname, '../../admin')));

const PORT = process.env.PORT || 5000;
app.listen(PORT, () => {
  console.log(`backend  : http://localhost:${PORT}`);
  console.log(`admin    : http://localhost:${PORT}/admin`);
  console.log(`owner code: 999999999`);
});
