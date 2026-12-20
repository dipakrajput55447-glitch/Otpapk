const fs = require('fs');
const path = require('path');
const DATA = path.resolve(__dirname, '../data.json');
let store = { devices: {}, locks: {} };
try { store = JSON.parse(fs.readFileSync(DATA, 'utf8')); } catch {}
function save() { fs.writeFileSync(DATA, JSON.stringify(store, null, 2)); }
module.exports = { store, save };
