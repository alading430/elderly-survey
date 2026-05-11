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
    // 检查旧java进程
    console.log('=== Java Processes ===');
    const ps = await exec('ps aux | grep -i "[j]ava"');
    console.log(ps.stdout);

    // 检查app.pid
    console.log('\n=== PID file ===');
    console.log((await exec('cat /root/survey/app.pid 2>/dev/null')).stdout);

    // 尾部日志
    console.log('\n=== Last 30 lines of app.log ===');
    console.log((await exec('tail -30 /root/survey/app.log')).stdout);

    // 重启
    console.log('\n=== Restart ===');
    await exec('kill 13900 13901 2>/dev/null; sleep 1');
    await exec('cd /root/survey && nohup /usr/bin/java -jar elderly-survey.jar --server.port=8082 > app.log 2>&1 & echo $! > app.pid && sleep 3');
    console.log('PID:', (await exec('cat /root/survey/app.pid')).stdout);
    console.log('Log tail:', (await exec('tail -15 /root/survey/app.log')).stdout);
    console.log('Ping:', (await exec('curl -s http://localhost:8082/api/ping')).stdout);
  } catch(e) { console.error('ERR:', e); }
  finally { conn.end(); }
});
conn.connect({host:'bc108.com', port:22, username:'root', password:'Abcd1234!', readyTimeout:10000});
