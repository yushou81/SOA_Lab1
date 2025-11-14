# 跨语言实验室资源管理系统文档

## P4.1 API 接口文档

### Java 网关公开的 API（端口 8080）

#### 人员管理 `/personnel`
| 方法 | 路径 | 描述 | 请求体 | 响应 |
| --- | --- | --- | --- | --- |
| GET | `/personnel` | 获取所有人员 | 无 | 200 + 人员数组 |
| GET | `/personnel/{userId}` | 获取指定人员 | 无 | 200 + 单条人员；404 未找到 |
| POST | `/personnel` | 创建人员 | `{ "userId": "2023001", "name": "...", "role": "student", "contactEmail": "..." }` | 201 + 创建结果 |
| PUT | `/personnel/{userId}` | 更新人员 | 任意可更新字段 | 200 + 更新后人员；404 未找到 |
| DELETE | `/personnel/{userId}` | 删除人员 | 无 | 204；404 未找到 |

#### 物资管理 `/materials`（转发到 Node 服务）
| 方法 | 路径 | 描述 | 请求体 | 响应 |
| --- | --- | --- | --- | --- |
| GET | `/materials` | 获取物资列表 | 无 | Node 服务响应 |
| GET | `/materials/{id}` | 获取单个物资 | 无 | Node 服务响应 |
| POST | `/materials` | 新增物资 | `{ "name": "...", "description": "...", "total_quantity": 5 }` | Node 服务响应 |
| PUT | `/materials/{id}` | 更新物资 | 物资字段 | Node 服务响应 |
| DELETE | `/materials/{id}` | 删除物资 | 无 | Node 服务响应 |

#### 借用管理 `/borrows`（转发到 Python 服务）
| 方法 | 路径 | 描述 | 请求体 | 响应 |
| --- | --- | --- | --- | --- |
| GET | `/borrows` | 获取借用记录列表 | 无 | Python 服务响应 |
| GET | `/borrows/{id}` | 获取单条借用记录 | 无 | Python 服务响应 |
| POST | `/borrows` | 创建借用记录（触发库存扣减） | `{ "user_id": "...", "material_id": 1, "due_date": "2025-01-01T10:00:00" }` | Python 服务响应 |
| PUT | `/borrows/{id}` | 更新借用记录（归还时触发库存归还） | `{"status": "returned", ...}` | Python 服务响应 |

### Node.js 物资服务（端口 8082）
| 方法 | 路径 | 描述 |
| --- | --- | --- |
| GET | `/materials` | 列出所有物资 |
| GET | `/materials/:id` | 查询物资 |
| POST | `/materials` | 新建物资，`available_quantity = total_quantity` |
| PUT | `/materials/:id` | 更新物资，自动保护库存不超过总数 |
| DELETE | `/materials/:id` | 删除物资 |
| POST | `/materials/:id/borrow` | 内部接口，库存 `available_quantity - 1` |
| POST | `/materials/:id/return` | 内部接口，库存 `available_quantity + 1` |

### Python 借用服务（端口 8081）
| 方法 | 路径 | 描述 |
| --- | --- | --- |
| GET | `/borrows` | 列出所有借用记录 |
| GET | `/borrows/<id>` | 查询借用记录 |
| POST | `/borrows` | 调 Node `/materials/{id}/borrow`，成功后写 `borrow_records` |
| PUT | `/borrows/<id>` | 更新记录；若 `status` -> `returned`，则调 `/materials/{id}/return` 并写回归还时间 |
| DELETE | `/borrows/<id>` | 删除记录（实验用途） |

## P4.2 Java 类图（Mermaid）
```mermaid
classDiagram
    class LabGatewayApplication

    class AppConfig {
        +RestTemplate restTemplate()
    }

    class GlobalCorsConfig {
        +addCorsMappings()
    }

    class Personnel {
        +String userId
        +String name
        +String role
        +String contactEmail
        +Instant createdAt
    }

    class PersonnelRepository {
    }

    class PersonnelService {
        +List findAll()
        +Personnel findById(userId)
        +Personnel create(personnel)
        +Personnel update(userId, payload)
        +void delete(userId)
    }

    class PersonnelController {
        +listAll()
        +getOne()
        +create()
        +update()
        +delete()
    }

    class GatewayMaterialsController {
        +listMaterials()
        +getMaterial()
        +createMaterial()
        +updateMaterial()
        +deleteMaterial()
    }

    class GatewayBorrowsController {
        +listBorrows()
        +getBorrow()
        +createBorrow()
        +updateBorrow()
    }

    LabGatewayApplication --> PersonnelController
    AppConfig --> GatewayMaterialsController
    AppConfig --> GatewayBorrowsController
    PersonnelController --> PersonnelService
    PersonnelService --> PersonnelRepository
    PersonnelRepository --> Personnel
    GatewayMaterialsController --> AppConfig
    GatewayBorrowsController --> AppConfig
```

## P4.3 可能的困难与解决方案
1. **网络延迟 / 服务雪崩**：跨语言微服务需多次 HTTP 调用，慢服务会拖垮整体。解决：使用连接池、请求超时、熔断/重试策略，并在 Java 网关中增加 Hystrix/Resilience4j 等容错机制。
2. **数据一致性**：借用流程需要同时修改库存和借用记录，跨进程事务难以保证。解决：在 Node 服务中使用事务锁（`FOR UPDATE`）保护库存，必要时引入消息队列或补偿事务保证最终一致性。
3. **CORS 与跨域调用**：前端直接访问三个服务会被浏览器拦截。解决：在 Node/Python/Java 中统一开启 CORS（示例中的 `cors()`、`flask-cors`、`GlobalCorsConfig`），或通过 Java 网关统一出口。
4. **配置管理与安全**：数据库和服务地址散落在多个语言的配置文件中。解决：使用 `.env`、环境变量或配置中心统一管理敏感信息，生产环境利用 Kubernetes Secret / Vault。
5. **错误传播与可观测性**：下游服务的错误信息可能丢失。解决：网关保持 ResponseEntity 的状态码 & body 回传前端，并在三个服务中统一日志格式，配合集中日志/链路追踪。

## P4.4 四人小组分工建议
1. **Java 网关负责人（成员 A）**：搭建 Spring Boot、实现 Personnel 模块、RestTemplate 网关、全局 CORS、统一配置；保证 8080 网关可运行。
2. **Node.js 物资服务负责人（成员 B）**：编写 Express API、数据库连接池、库存内部接口、部署脚本及接口单测。
3. **Python 借用服务负责人（成员 C）**：Flask + SQLAlchemy 模型、借用 CRUD、调用 Node 库存接口、异常回滚逻辑。
4. **测试与文档负责人（成员 D）**：撰写 API 文档、类图、困难总结以及 E2E 测试脚本，协调三方接口联调并记录实验报告。

每位成员在完成主职责后互相 Review，提高代码一致性，并安排一次联调会完成端到端验证。
