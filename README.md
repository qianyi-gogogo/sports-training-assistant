# Sports Training Assistant / 体育训练助手

以个人实际使用为目标的 Java 21 + Spring Boot + MySQL 应用。支持账号、身体档案、力量测试、目标版本、训练记录、周期计划与 AI 训练指导。

## 本地启动（Windows CMD）

1. 确保 Java 21、MySQL 已启动，数据库 `sports_training_assistant` 和用户 `sports_app` 已存在，且用户对数据库有权限。
2. 在项目目录运行（不要将真实密码提交到 Git）：

```cmd
set DB_PASSWORD=your_mysql_password
set SPRING_PROFILES_ACTIVE=local
set OPENAI_API_KEY=your_api_key
mvnw.cmd spring-boot:run
```

打开 http://localhost:8080/ 注册或登录。AI 密钥可不填，此时其他功能可正常使用。ChatGPT Plus 订阅不等同于 API 额度，API 服务可能独立计费。

默认 AI 模型为 gpt-4.1-mini；如需替换可设置 `AI_MODEL`。可选 `AI_ENDPOINT` 指向可信的兼容 Chat Completions 的 HTTPS 地址。不要在网页输入密钥。

本地 profile 采用 Hibernate update（不会主动删表）；已有数据库建议先备份。默认 profile 仍为 validate，已有数据库可以使用 `database/001-training-entries.sql` 添加新表，不会覆盖原数据。

## 使用方式

- 身体与力量：首次填写必要信息，之后按需更新；力量更新替换该动作的当前测试记录。
- 目标：五个目标全排序，保存会增加新版本。
- 周期计划：七天内自由安排训练/休息/主动恢复；每次保存均保留旧计划。
- 训练记录：每组输入重量、次数、可选 RIR；0 kg 表示自重、负数代表辅助；真实训练和计划分离。
- AI：分析、调整、生成三个模式。AI 建议不自动写入数据库；草案由用户编辑确认。AI 仅在点按请求时发送身体/训练数据，不发送账号邮箱或密码。
- 历史：计划和训练历史每页30条，保留完整记录；AI 上下文使用近30日的记录（各最多100条）及累计记录数。

## 验证

```cmd
mvnw.cmd test
```

原测试中存在数据库集成测试，需要真实的测试数据库设置。不要直接用含真实个人数据的数据库做测试。当前账号邮箱验证、邮件找回密码尚未实现，不建议将此版本直接开放给公网。公网部署还需 HTTPS、限流与安全审查。
