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

## 使用自己的 ChatGPT 账号（Windows 本地个人使用）

这是可选的官方 Sign in with ChatGPT DevKit 接入，独立于 API Key。仅用于个人本地非商业用途；远程托管或商业使用需要另行获得授权。不会读取已有聊天记录或记忆。符合条件的用户需要在官方授权页同意使用订阅额度；不自动切换到 API Key。

1. 安装 Node.js 22.12 或更高版本。
2. 项目根目录 PowerShell 执行：
   ```powershell
   powershell -NoProfile -ExecutionPolicy Bypass -File .\integrations\chatgpt-local\setup.ps1
   ```
   该脚本在单独目录下载固定版本官方 DevKit 并构建本地 SDK，不安装到浏览器。SDK 许可详见其 LICENSE。
3. 停止旧服务器，确保数据库密码已配置后运行：
   ```powershell
   $env:SPRING_PROFILES_ACTIVE = "chatgpt-local"
   .\mvnw.cmd spring-boot:run
   ```
4. 浏览器打开 http://127.0.0.1:8080/ 并登录本软件，进入 AI 助手，选择 ChatGPT 账号，点击登录并在官方浏览器页面授权。授权完成后尝试分析模式。需要退出时点击断开或到 ChatGPT 用量设置管理授权。

该 profile 将服务器限制在 127.0.0.1；不能在手机上通过局域网使用。Windows DPAPI 当前用户加密储存凭证于用户目录 AppData/Local/SportsTrainingAssistant/chatgpt，按本软件用户 ID 分离，不提交 Git。AI 请求仍使用现有训练数据和计划校验逻辑。无可用额度、授权失效或 SDK 未安装时显式报错，不会自动产生 API 费用。
