# SOA-Lab1 实验启动指南

本项目包含三个独立微服务 + 文档：

| 目录 | 语言/框架 | 端口 | 职责 |
| --- | --- | --- | --- |
| `material-service/` | Node.js + Express | `8082` | 物资 CRUD 与库存内部接口 |
| `borrow-service/` | Python + Flask | `8081` | 借用记录 CRUD，并调用物资服务更新库存 |
| `lab-gateway/` | Java + Spring Boot | `8080` | 人员管理与统一网关 |
| `REPORT.md` | Markdown | — | API 文档、类图、困难分析、分工 |

## 0. 环境准备
1. 安装 MySQL 8，并执行 `schema.sql` 中的建库建表语句（确保存在数据库 `lab_soa_db`，账号 `root/123456`）。
2. Node.js ≥ 18（建议开启 `nvm`）；
3. Python ≥ 3.10，并可创建虚拟环境；
4. Java 17、Maven 3.9+；
5. 若需要跨终端访问，请在 `.env` 或配置中调整数据库 / 服务地址。

## 1. 启动 Node.js 物资服务（material-service）
```bash
cd material-service
npm install          # 如已安装可跳过
cp .env.example .env # 若不存在可直接在 .env 内设置 DB_HOST 等变量
npm start
```
- 默认监听 `http://127.0.0.1:8082`
- 提供 `/materials` CRUD 以及 `/materials/:id/borrow`、`/materials/:id/return` 内部接口

## 2. 启动 Python 借用服务（borrow-service）
```bash
cd borrow-service
python3 -m venv .venv
source .venv/bin/activate
pip install -r requirements.txt   # 需联网
export DATABASE_URL="mysql+pymysql://root:123456@127.0.0.1/lab_soa_db"  # 可按需调整
python app.py
```
- 默认监听 `http://127.0.0.1:8081`
- POST `/borrows` 会先调用 Node 服务扣减库存；PUT `/borrows/{id}` 改为 `returned` 时触发归还

## 3. 启动 Java 网关（lab-gateway）
```bash
cd lab-gateway
mvn spring-boot:run
```
- 默认监听 `http://127.0.0.1:8080`
- `/personnel`：人员 CRUD（直连数据库）
- `/materials`、`/borrows`：转发至 8082 与 8081 服务
- 通过 `application.properties` 可修改数据库和下游服务地址（`services.materials.base-url` / `services.borrows.base-url`）

## 4. 联调验证
1. 确保 MySQL 正常、三项服务依次启动；
2. 使用 API 客户端（例如 Postman/curl）访问网关：
   - `GET http://127.0.0.1:8080/personnel`
   - `POST http://127.0.0.1:8080/materials` 添加物资
   - `POST http://127.0.0.1:8080/borrows` 创建借用（需准备人员与物资数据）
3. 观察 Node/Python 服务日志确认库存变动；数据库中 `materials`、`borrow_records`、`personnel` 表应同步变化。

## 5. 常见问题
- **依赖安装失败**：确认代理或本地网络可访问 npm / PyPI / Maven 中央仓库。
- **数据库连接报错**：检查 `.env`、`application.properties`、`DATABASE_URL` 中的主机、端口与账号密码。
- **端口占用**：修改各服务的端口（Node `.env` 中 `PORT`、Flask `app.run(port=...)`、Spring `server.port`），并保持网关的下游地址同步。

完成联调后，请参考 `REPORT.md` 撰写实验报告或补充截图。祝实验顺利！
