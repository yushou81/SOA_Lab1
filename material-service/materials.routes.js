const express = require('express');
const pool = require('./db');

const router = express.Router();

const handleError = (res, error) => {
  console.error('Material service error:', error);
  res.status(500).json({ message: 'Server error' });
};

router.get('/', async (_req, res) => {
  try {
    const [rows] = await pool.query('SELECT * FROM materials ORDER BY material_id DESC');
    res.json(rows);
  } catch (error) {
    handleError(res, error);
  }
});

router.get('/:id', async (req, res) => {
  try {
    const [rows] = await pool.query('SELECT * FROM materials WHERE material_id = ?', [req.params.id]);
    if (!rows.length) {
      return res.status(404).json({ message: 'Material not found' });
    }
    res.json(rows[0]);
  } catch (error) {
    handleError(res, error);
  }
});

router.post('/', async (req, res) => {
  const { name, description, total_quantity } = req.body;
  if (!name || total_quantity == null) {
    return res.status(400).json({ message: 'name and total_quantity are required' });
  }

  try {
    const [result] = await pool.query(
      `INSERT INTO materials (name, description, total_quantity, available_quantity)
       VALUES (?, ?, ?, ?)`,
      [name, description || null, total_quantity, total_quantity]
    );

    const [rows] = await pool.query('SELECT * FROM materials WHERE material_id = ?', [result.insertId]);
    res.status(201).json(rows[0]);
  } catch (error) {
    handleError(res, error);
  }
});

router.put('/:id', async (req, res) => {
  const { name, description, total_quantity, available_quantity, status } = req.body;
  try {
    const [result] = await pool.query('SELECT * FROM materials WHERE material_id = ?', [req.params.id]);
    if (!result.length) {
      return res.status(404).json({ message: 'Material not found' });
    }

    const material = result[0];
    const newTotal = total_quantity != null ? total_quantity : material.total_quantity;
    const newAvailable =
      available_quantity != null
        ? Math.min(available_quantity, newTotal)
        : Math.min(material.available_quantity, newTotal);

    await pool.query(
      `UPDATE materials
       SET name = ?, description = ?, total_quantity = ?, available_quantity = ?, status = ?
       WHERE material_id = ?`,
      [
        name || material.name,
        description !== undefined ? description : material.description,
        newTotal,
        newAvailable,
        status || material.status,
        req.params.id,
      ]
    );

    const [updated] = await pool.query('SELECT * FROM materials WHERE material_id = ?', [req.params.id]);
    res.json(updated[0]);
  } catch (error) {
    handleError(res, error);
  }
});

router.delete('/:id', async (req, res) => {
  try {
    const [result] = await pool.query('DELETE FROM materials WHERE material_id = ?', [req.params.id]);
    if (!result.affectedRows) {
      return res.status(404).json({ message: 'Material not found' });
    }
    res.status(204).send();
  } catch (error) {
    handleError(res, error);
  }
});

router.post('/:id/borrow', async (req, res) => {
  const materialId = req.params.id;
  const conn = await pool.getConnection();
  try {
    await conn.beginTransaction();
    const [rows] = await conn.query('SELECT * FROM materials WHERE material_id = ? FOR UPDATE', [materialId]);
    if (!rows.length) {
      await conn.rollback();
      conn.release();
      return res.status(404).json({ message: 'Material not found' });
    }

    const material = rows[0];
    if (material.available_quantity <= 0) {
      await conn.rollback();
      conn.release();
      return res.status(400).json({ message: '库存不足' });
    }

    await conn.query(
      'UPDATE materials SET available_quantity = available_quantity - 1 WHERE material_id = ?',
      [materialId]
    );
    await conn.commit();
    res.json({ message: '库存更新成功' });
  } catch (error) {
    await conn.rollback();
    handleError(res, error);
  } finally {
    conn.release();
  }
});

router.post('/:id/return', async (req, res) => {
  const materialId = req.params.id;
  const conn = await pool.getConnection();
  try {
    await conn.beginTransaction();
    const [rows] = await conn.query('SELECT * FROM materials WHERE material_id = ? FOR UPDATE', [materialId]);
    if (!rows.length) {
      await conn.rollback();
      conn.release();
      return res.status(404).json({ message: 'Material not found' });
    }

    const material = rows[0];
    if (material.available_quantity >= material.total_quantity) {
      await conn.rollback();
      conn.release();
      return res.status(400).json({ message: '库存已满' });
    }

    await conn.query(
      'UPDATE materials SET available_quantity = available_quantity + 1 WHERE material_id = ?',
      [materialId]
    );
    await conn.commit();
    res.json({ message: '归还成功' });
  } catch (error) {
    await conn.rollback();
    handleError(res, error);
  } finally {
    conn.release();
  }
});

module.exports = router;
