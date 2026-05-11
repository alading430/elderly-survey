const {Client} = require('ssh2');
const conn = new Client();
function exec(cmd) {
  return new Promise((res, rej) => {
    conn.exec(cmd, (e, s) => {
      if (e) return rej(e);
      let out='', err='';
      s.on('data', d => out += d);
      s.stderr.on('data', d => err += d);
      s.on('close', () => res({stdout: out.trim(), stderr: err.trim()}));
    });
  });
}
conn.on('ready', async () => {
  try {
    // 先杀旧的
    await exec('kill -9 $(ps aux | grep "elderly-survey" | grep -v grep | awk \'{print $2}\') 2>/dev/null; sleep 1');
    console.log('=== Kill done ===');

    // 移除H2数据库文件
    await exec('rm -rf /root/survey/data');
    console.log('=== H2 data removed ===');

    // 用MySQL配置启动（使用旧的application-prod.properties）
    const r = await exec('cd /root/survey && nohup /usr/lib/jvm/java-17-amazon-corretto/bin/java -jar elderly-survey.jar --server.port=8082 --spring.config.additional-location=/opt/elderly-survey/application-prod.properties > app.log 2>&1 & echo $! > app.pid');
    await require('timers/promises').setTimeout(5000);
    console.log('PID:', (await exec('cat /root/survey/app.pid')).stdout);
    const log = (await exec('tail -30 /root/survey/app.log'));
    console.log('Log:', log.stdout);
    if (log.stderr) console.error('Err:', log.stderr);

    // 验证
    const ping = await exec('curl -s http://localhost:8082/api/ping');
    const me = await exec('curl -s -u admin:Abcd1234! http://localhost:8082/api/admin/me');
    const sv = await exec('curl -s http://localhost:8082/api/surveys');
    console.log('\nPing:', ping.stdout.substring(0, 100));
    console.log('Auth:', me.stdout.substring(0, 200));
    console.log('Surveys count:', sv.stdout.length > 0 ? 'has data' : 'empty');
  } catch(e) { console.error('ERR:', e); }
  finally { conn.end(); }
});
conn.connect({host:'bc108.com', port:22, username:'root', password:'Abcd1234!', readyTimeout:10000});
