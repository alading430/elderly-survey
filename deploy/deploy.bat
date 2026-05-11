@echo off
chcp 65001 >nul
echo === 部署社区养老调研系统（带账号权限） ===

set SERVER=root@bc108.com
set PW=Abcd1234!

echo [1] 停止旧服务...
plink -batch -pw %PW% %SERVER% "kill $(cat /root/survey/app.pid 2>/dev/null) 2>/dev/null; sleep 1; echo 已停止"

echo [2] 上传后端JAR...
pscp -pw %PW% "D:\Work\鹤网软件\xhy\elderly-survey\backend\target\elderly-survey-1.0.0.jar" %SERVER%:/root/survey/elderly-survey.jar

echo [3] 启动新后端...
plink -batch -pw %PW% %SERVER% "cd /root/survey && rm -f app.log && nohup /usr/bin/java -jar elderly-survey.jar --server.port=8082 > app.log 2>&1 & echo $! > app.pid && sleep 3 && echo 已启动"

echo [4] 打包上传前端...
powershell -Command "& { Compress-Archive -Path 'D:\Work\鹤网软件\xhy\elderly-survey\frontend\dist\*' -DestinationPath 'D:\Work\鹤网软件\xhy\elderly-survey\frontend\dist.zip' -Force }"
pscp -pw %PW% "D:\Work\鹤网软件\xhy\elderly-survey\frontend\dist.zip" %SERVER%:/root/survey/dist.zip

echo [5] 解压前端...
plink -batch -pw %PW% %SERVER% "unzip -o /root/survey/dist.zip -d /usr/share/nginx/html/survey/ && nginx -s reload && echo 前端已更新"

echo [6] 验证...
plink -batch -pw %PW% %SERVER% "curl -s http://localhost:8082/api/ping"

echo === 部署完成 ===
pause
