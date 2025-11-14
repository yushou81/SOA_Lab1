import os
from datetime import datetime

import requests
from flask import Flask, jsonify, request
from flask_cors import CORS
from flask_sqlalchemy import SQLAlchemy
from sqlalchemy.exc import SQLAlchemyError

app = Flask(__name__)
CORS(app)

app.config['SQLALCHEMY_DATABASE_URI'] = os.getenv(
    'DATABASE_URL', 'mysql+pymysql://root:123456@127.0.0.1/lab_soa_db'
)
app.config['SQLALCHEMY_TRACK_MODIFICATIONS'] = False

db = SQLAlchemy(app)

MATERIAL_SERVICE_URL = os.getenv('MATERIAL_SERVICE_URL', 'http://127.0.0.1:8082')


class BorrowRecord(db.Model):
    __tablename__ = 'borrow_records'

    record_id = db.Column(db.Integer, primary_key=True)
    user_id = db.Column(db.String(50), nullable=False)
    material_id = db.Column(db.Integer, nullable=False)
    borrow_date = db.Column(db.DateTime, server_default=db.func.current_timestamp())
    due_date = db.Column(db.DateTime, nullable=False)
    return_date = db.Column(db.DateTime, nullable=True)
    status = db.Column(
        db.Enum('borrowed', 'returned', 'overdue'), nullable=False, default='borrowed'
    )

    def to_dict(self):
        return {
            'record_id': self.record_id,
            'user_id': self.user_id,
            'material_id': self.material_id,
            'borrow_date': self.borrow_date.isoformat() if self.borrow_date else None,
            'due_date': self.due_date.isoformat() if self.due_date else None,
            'return_date': self.return_date.isoformat() if self.return_date else None,
            'status': self.status,
        }


def parse_date(value):
    if not value:
        return None
    try:
        return datetime.fromisoformat(value)
    except ValueError as exc:
        raise ValueError('Invalid date format. Expect ISO 8601 string.') from exc


def call_material_service(material_id, action):
    url = f'{MATERIAL_SERVICE_URL}/materials/{material_id}/{action}'
    response = requests.post(url, timeout=5)
    if response.status_code >= 400:
        message = response.json().get('message') if response.headers.get('Content-Type') == 'application/json' else response.text
        raise ValueError(message or '远程服务调用失败')


@app.route('/borrows', methods=['GET'])
def list_borrows():
    records = BorrowRecord.query.order_by(BorrowRecord.record_id.desc()).all()
    return jsonify([record.to_dict() for record in records])


@app.route('/borrows/<int:record_id>', methods=['GET'])
def get_borrow(record_id):
    record = BorrowRecord.query.get(record_id)
    if not record:
        return jsonify({'message': 'Borrow record not found'}), 404
    return jsonify(record.to_dict())


@app.route('/borrows', methods=['POST'])
def create_borrow():
    data = request.get_json() or {}
    user_id = data.get('user_id')
    material_id = data.get('material_id')
    due_date_str = data.get('due_date')

    if not all([user_id, material_id, due_date_str]):
        return jsonify({'message': 'user_id, material_id and due_date are required'}), 400

    try:
        due_date = parse_date(due_date_str)
        call_material_service(material_id, 'borrow')

        record = BorrowRecord(
            user_id=user_id,
            material_id=material_id,
            due_date=due_date,
            status='borrowed',
        )
        db.session.add(record)
        db.session.commit()
        return jsonify(record.to_dict()), 201
    except ValueError as err:
        db.session.rollback()
        return jsonify({'message': str(err)}), 400
    except (requests.RequestException, SQLAlchemyError) as err:
        db.session.rollback()
        return jsonify({'message': 'Server error', 'detail': str(err)}), 500


@app.route('/borrows/<int:record_id>', methods=['PUT'])
def update_borrow(record_id):
    record = BorrowRecord.query.get(record_id)
    if not record:
        return jsonify({'message': 'Borrow record not found'}), 404

    data = request.get_json() or {}
    try:
        if 'due_date' in data and data['due_date']:
            record.due_date = parse_date(data['due_date'])

        if 'status' in data:
            new_status = data['status']
            if new_status not in {'borrowed', 'returned', 'overdue'}:
                return jsonify({'message': 'Invalid status'}), 400

            if new_status == 'returned' and record.status != 'returned':
                call_material_service(record.material_id, 'return')
                record.return_date = datetime.utcnow()
            record.status = new_status

        db.session.commit()
        return jsonify(record.to_dict())
    except ValueError as err:
        db.session.rollback()
        return jsonify({'message': str(err)}), 400
    except (requests.RequestException, SQLAlchemyError) as err:
        db.session.rollback()
        return jsonify({'message': 'Server error', 'detail': str(err)}), 500


@app.route('/borrows/<int:record_id>', methods=['DELETE'])
def delete_borrow(record_id):
    record = BorrowRecord.query.get(record_id)
    if not record:
        return jsonify({'message': 'Borrow record not found'}), 404
    try:
        db.session.delete(record)
        db.session.commit()
        return '', 204
    except SQLAlchemyError as err:
        db.session.rollback()
        return jsonify({'message': 'Server error', 'detail': str(err)}), 500


@app.route('/health', methods=['GET'])
def health():
    return jsonify({'status': 'ok'})


if __name__ == '__main__':
    app.run(host='0.0.0.0', port=8081)
