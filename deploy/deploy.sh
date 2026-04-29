#!/bin/bash
# 社区养老调研系统 - 服务器端部署脚本
# 用法：在阿里云服务器上执行
# 前提：MySQL已安装，JRE 17+已安装，nginx已运行

set -e

APP_DIR="/opt/elderly-survey"
JAR_FILE="elderly-survey-1.0.0.jar"
NGINX_CONF="/etc/nginx/conf.d/elderly-survey.conf"
MYSQL_DB="elderly_survey"
MYSQL_USER="root"

echo "===== 社区养老调研系统 服务器部署 ====="

# 1. 创建应用目录
echo "[1/6] 创建应用目录..."
mkdir -p $APP_DIR
mkdir -p $APP_DIR/data
mkdir -p $APP_DIR/logs

# 2. 复制部署文件
echo "[2/6] 复制部署文件..."
cp ./$JAR_FILE $APP_DIR/
rm -rf $APP_DIR/frontend-dist
# 解压前端dist到frontend-dist目录
mkdir -p $APP_DIR/frontend-dist
unzip -o ./survey-frontend-dist.zip -d $APP_DIR/frontend-dist/

# 3. 创建MySQL数据库
echo "[3/6] 初始化MySQL数据库..."
mysql -u $MYSQL_USER -p${MYSQL_PASSWORD:-your_password} -e "
CREATE DATABASE IF NOT EXISTS $MYSQL_DB DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
" 2>/dev/null || echo "警告：MySQL连接失败，请手动创建数据库"

# 4. 创建application-prod.properties
echo "[4/6] 配置生产环境..."
cat > $APP_DIR/application-prod.properties << 'PROPS'
spring.application.name=elderly-survey
server.port=8082
server.servlet.context-path=/survey

spring.datasource.url=jdbc:mysql://localhost:3306/elderly_survey?useUnicode=true&characterEncoding=utf-8&serverTimezone=Asia/Shanghai&useSSL=false
spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver
spring.datasource.username=root
spring.datasource.password=your_password

spring.h2.console.enabled=false

spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=false
spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.MySQLDialect

spring.jackson.date-format=yyyy-MM-dd HH:mm:ss
spring.jackson.time-zone=Asia/Shanghai
spring.jackson.serialization.write-dates-as-timestamps=false

app.cors.allowed-origins=*
PROPS

# 5. 配置Nginx
echo "[5/6] 配置Nginx..."
cp ./nginx.conf $NGINX_CONF
nginx -t && nginx -s reload
echo "Nginx配置已生效"

# 6. 创建systemd服务并启动
echo "[6/6] 创建系统服务..."
cat > /etc/systemd/system/elderly-survey.service << 'SERVICE'
[Unit]
Description=社区养老调研系统
After=network.target mysql.service

[Service]
ExecStart=/usr/bin/java -jar /opt/elderly-survey/elderly-survey-1.0.0.jar \
    --spring.config.additional-location=/opt/elderly-survey/application-prod.properties
WorkingDirectory=/opt/elderly-survey
Restart=always
RestartSec=10
User=root
StandardOutput=append:/opt/elderly-survey/logs/app.log
StandardError=append:/opt/elderly-survey/logs/error.log

[Install]
WantedBy=multi-user.target
SERVICE

systemctl daemon-reload
systemctl enable elderly-survey
systemctl start elderly-survey
systemctl status elderly-survey --no-pager

echo ""
echo "===== 部署完成 ====="
echo "前端: http://bc108.com/survey/"
echo "后端: http://bc108.com/survey/api/ping"
echo "日志: tail -f $APP_DIR/logs/app.log"
echo ""
echo "⚠️ 别忘了："
echo "  1. 修改 application-prod.properties 中的 MySQL 密码"
echo "  2. 确认 Nginx SSL 证书路径正确"
echo "  3. 防火墙放行 8082 端口（如使用独立端口）"
