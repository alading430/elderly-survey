# 社区养老调研与决策支持系统

## 架构

```
前端 (Vue 3 + Vite) → 后端 API (Spring Boot 3.2.5) → 数据库 (H2/MySQL)
     port 3001             port 8080
```

## 本地开发

```bash
# 启动后端
cd backend
mvn spring-boot:run

# 启动前端
cd frontend
npm install
npm run dev -- --port 3001

# 访问
# 前端: http://localhost:3001/admin
# 填写页: http://localhost:3001/survey/1
```

## 生产部署 (阿里云 bc108.com)

### 1. 打包构建

```bash
# 后端 jar
cd backend
mvn clean package -DskipTests
# 输出: target/elderly-survey-1.0.0.jar

# 前端 dist
cd frontend
npm install
npm run build
# 输出: dist/ 目录
```

### 2. 数据库初始化

```bash
mysql -u root -p < deploy/init.sql
```

### 3. 上传到服务器

```bash
scp deploy/* root@bc108.com:/opt/elderly-survey/
```

### 4. 服务器配置

- `application-prod.properties` — 填写 MySQL 用户名密码
- `deploy/nginx.conf` — 配置子路径 `/survey/` 的反代
- 使用 systemd 管理后端进程

详细参考 `deploy/deploy.sh`

## 子路径部署

系统部署在 `https://bc108.com/survey/` 下：
- 前端静态文件: `/survey/` 
- 后端 API: `/survey/api/` → 代理到 `localhost:8080/api/`

## 修改的文件清单

| 文件 | 修改内容 |
|------|---------|
| `backend/.../model/Survey.java` | 新增 `@Transient answerCount` 字段 |
| `backend/.../model/SurveyQuestion.java` | options 加 `@JsonRawValue` 保证输出为 JSON 数组 |
| `backend/.../service/SurveyService.java` | `getAllSurveys()` 填充 answerCount；`getSurveyWithQuestions()` 也填充 |
| `frontend/src/views/admin/SurveyForm.vue` | options 兼容 JSON 字符串和数组两种格式 |
| `frontend/vite.config.js` | 新增 `base: '/survey/'` 支持子路径部署 |
| `backend/.../resources/application-prod.properties` | 新建，MySQL 生产配置 |
| `deploy/` | 新建目录，含部署脚本、Nginx 配置、SQL 初始化脚本 |
