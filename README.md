# 大学生创新创业训练计划管理系统

基于 `Spring Boot 3 + Thymeleaf + Spring Security + JPA + H2` 的 B/S 架构管理系统，用于支撑大学生创新创业训练计划的账户管理、项目结题填报、校级/院级分级项目管理与权限隔离。

## 技术栈

- 后端：Spring Boot 3.5、Spring MVC、Spring Security、Spring Data JPA
- 前端：Thymeleaf、Bootstrap 5、原生 JavaScript、CSS
- 数据库：H2 文件数据库
- 构建：Maven Wrapper
- 密码安全：BCrypt

## 功能范围

- 统一账户体系：管理员、二级学院管理员、教师、学生
- 账户能力：登录、修改密码、初始密码重置
- 账户检索：学生按姓名/学号/学院/专业查询，教师按姓名/工号/学院/研究方向查询
- 学生结题：仅对本人主持或参与的项目发起结题，支持草稿保存、附件上传、正式提交后不可撤回
- 项目管理：校级管理员全量管理，院级管理员仅限本院数据
- 审核能力：项目阶段修改、结题审核、项目导出、异常项目删除

## 默认演示账号

初始密码统一为 `Init@123456`

- `admin`：校级管理员
- `csadmin`：计算机学院管理员
- `bizadmin`：经济管理学院管理员
- `t_li`：教师
- `s_zhangsan`：学生
- `s_lisi`：学生

## 本地运行

```bash
./mvnw test
./mvnw spring-boot:run
```

Windows PowerShell：

```powershell
.\mvnw.cmd test
.\mvnw.cmd spring-boot:run
```

启动后访问：`http://localhost:8080`

## 数据与文件

- H2 数据库文件：`./data/innovation-plan`
- 附件上传目录：`./uploads`
- H2 控制台：`/h2-console`

## 权限说明

- `ADMIN`：查看和管理所有学院项目，支持删除异常项目、导出全部数据
- `COLLEGE_ADMIN`：仅可查看和管理本院项目及账户，不可跨院访问
- `STUDENT`：仅可对本人主持或参与项目发起结题，不可访问管理后台
- 服务层包含二次权限校验，避免仅靠前端隐藏造成越权

## 测试覆盖

当前已包含的自动化测试：

- 管理员可访问项目管理页
- 院级管理员无法看到其他学院项目
- 学生不可访问项目管理页
- 学生可提交本人项目结题申请

## 交付建议

生产部署时建议：

- 使用 MySQL/PostgreSQL 替换 H2
- 通过 Nginx 或 Caddy 提供 HTTPS 反向代理
- 将 `app.default-password`、数据库连接和上传路径改为环境变量配置
- 对附件下载、审计日志、导出报表进一步扩展

## Zeabur 部署

1.  Fork 本仓库到你的 GitHub
2.  在 Zeabur 控制台创建项目，选择 GitHub 集成
3.  在 GitHub 仓库 Settings → Secrets 中添加 `ZEABUR_TOKEN`
4.  在 Settings → Variables 中添加 `ZEABUR_SERVICE_ID`
5.  推送代码到 main 分支即可自动部署
