# 数据库迁移约定

项目运行库使用 MySQL 8，Flyway 脚本位于 `src/main/resources/db/migration_mysql`。

## 不可变历史

- `V1` 到 `V18` 是已经执行过的历史版本，不修改、不重命名、不重排。
- 当前实际存在 17 个脚本，`V12` 历史上缺号。
- 不补 `V12`。补历史版本可能被 Flyway 按乱序规则跳过，导致新库和旧库结构不一致。
- 下一次真实数据库结构变化从 `V19` 开始。

## 两套测试的边界

`mvn test` 使用 H2 并关闭 Flyway，适合快速验证 Java 业务逻辑，但不能证明 MySQL 迁移脚本可用。

真实 MySQL 验证单独执行：

```powershell
powershell -ExecutionPolicy Bypass -File .\verify-mysql-migrations.ps1
```

脚本会：

1. 启动一个随机命名的临时 MySQL 8 容器。
2. 使用随机 root 密码和空数据库。
3. 通过 Flyway 执行全部 MySQL 迁移。
4. 检查最终版本、表、字段、索引、外键、预置角色和 BCrypt 密码。
5. 删除临时容器，不接触现有业务数据库和 `db_data` 数据卷。

如果失败后需要查看容器：

```powershell
powershell -ExecutionPolicy Bypass -File .\verify-mysql-migrations.ps1 -KeepContainer
```

脚本会在输出中保留临时容器名称，可继续查看日志或连接排查。

## 新迁移检查清单

新增迁移前：

- 从当前最高版本加一，例如 `V19__add_task_priority.sql`。
- 不修改已提交的旧脚本。
- 在空 MySQL 8 上执行完整迁移验证。
- 如果迁移包含数据回填，同时验证迁移前后的数据数量与归属关系。
- 为新增字段和索引补充真实 MySQL 断言。
- 迁移失败时不要直接清理生产数据卷，应先保留日志、定位失败版本并修复新脚本。
