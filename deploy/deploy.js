// 部署脚本 - 使用 ssh2 库（支持密码认证）
const { Client } = require('ssh2');
const path = require('path');
const fs = require('fs');

const HOST = 'bc108.com';
const PORT = 22;
const USER = 'root';
const PASS = 'Abcd1234!';

function resolvePath(p) {
  return fs.realpathSync(p);
}

async function run() {
  const conn = new Client();

  function exec(cmd) {
    return new Promise((resolve, reject) => {
      console.log(`> ${cmd}`);
      conn.exec(cmd, (err, stream) => {
        if (err) return reject(err);
        let stdout = '';
        let stderr = '';
        stream.on('data', d => stdout += d.toString());
        stream.stderr.on('data', d => stderr += d.toString());
        stream.on('close', (code) => {
          if (stdout.trim()) console.log(stdout.trim());
          if (stderr.trim()) console.error(stderr.trim());
          resolve({ code, stdout: stdout.trim(), stderr: stderr.trim() });
        });
      });
    });
  }

  function sftpPut(local, remote) {
    return new Promise((resolve, reject) => {
      conn.sftp((err, sftp) => {
        if (err) return reject(err);
        const size = Math.round(fs.statSync(local).size / 1024 / 1024 * 10) / 10;
        console.log(`  Upload: ${path.basename(local)} (${size} MB)`);
        sftp.fastPut(local, remote, (err) => {
          if (err) reject(err);
          else resolve();
        });
      });
    });
  }

  try {
    console.log('=== 连接服务器 ===');
    await new Promise((resolve, reject) => {
      conn.on('ready', resolve);
      conn.connect({ host: HOST, port: PORT, username: USER, password: PASS, readyTimeout: 10000 });
      conn.on('error', reject);
    });
    console.log('已连接!\n');

    // Step 0: 确保目录
    console.log('=== 准备目录 ===');
    await exec('mkdir -p /root/survey /usr/share/nginx/html/survey');

    // Step 1: 上传JAR
    console.log('\n=== 上传后端JAR ===');
    await sftpPut(resolvePath('D:\\Work\\鹤网软件\\xhy\\elderly-survey\\backend\\target\\elderly-survey-1.0.0.jar'), '/root/survey/elderly-survey.jar');
    console.log('JAR上传完成');

    // Step 2: 上传前端zip
    console.log('\n=== 上传前端 ===');
    await sftpPut(resolvePath('D:\\Work\\鹤网软件\\xhy\\elderly-survey\\frontend\\dist.zip'), '/root/survey/dist.zip');
    console.log('前端zip上传完成');

    // Step 3: 重启后端
    console.log('\n=== 重启后端 ===');
    await exec('kill $(cat /root/survey/app.pid 2>/dev/null) 2>/dev/null; sleep 1; echo "旧进程已停止"');
    await exec('cd /root/survey && rm -f app.log && nohup /usr/bin/java -jar elderly-survey.jar --server.port=8082 > app.log 2>&1 & echo $! > app.pid && sleep 2 && tail -3 app.log');

    // Step 4: 更新前端
    console.log('\n=== 更新前端 ===');
    await exec('unzip -o /root/survey/dist.zip -d /usr/share/nginx/html/survey/');
    await exec('nginx -s reload');

    // Step 5: 验证
    console.log('\n=== 验证 ===');
    const pong = await exec('curl -s http://localhost:8082/api/ping');
    const auth = await exec('curl -s -u admin:Abcd1234! http://localhost:8082/api/admin/me');

    console.log('\n========== 部署完成 ==========');
    console.log('健康检查:', pong.stdout);
    console.log('认证测试:', auth.stdout);
    console.log('管理后台: https://bc108.com/survey/admin');
    console.log('登录账号: admin / Abcd1234!');
  } catch (err) {
    console.error('部署失败:', err.stack);
  } finally {
    conn.end();
  }
}

run();
