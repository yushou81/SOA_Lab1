require('dotenv').config();
const express = require('express');
const cors = require('cors');
const materialsRouter = require('./materials.routes');

const app = express();

app.use(cors());
app.use(express.json());

app.use('/materials', materialsRouter);

app.get('/health', (_req, res) => res.json({ status: 'ok' }));

const PORT = process.env.PORT || 8082;
app.listen(PORT, () => {
  console.log(`Material service listening on port ${PORT}`);
});
