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
    console.log('=== Kill old survey process ===');
    const r1 = await exec('ps aux | grep elderly-survey | grep -v grep');
    console.log('Current:', r1.stdout);
    // 硬kill
    await exec('kill -9 $(ps aux | grep "elderly-survey" | grep -v grep | awk \'{print $2}\') 2>/dev/null');
    await exec('sleep 1');
    console.log('Killed');
    console.log('=== Start with Java 17 ===');
    const r2 = await exec('cd /root/survey && nohup /usr/lib/jvm/java-17-amazon-corretto/bin/java -jar elderly-survey.jar --server.port=8082 > app.log 2>&1 & echo $! > app.pid');
    console.log('Start result:', r2.stdout);
    await require('timers/promises').setTimeout(3000);
    console.log('PID:', (await exec('cat /root/survey/app.pid')).stdout);
    console.log('Log:', (await exec('tail -10 /root/survey/app.log')).stdout);
    console.log('Ping:', (await exec('curl -s http://localhost:8082/api/ping')).stdout);
    console.log('\n=== DONE ===');
  } catch(e) { console.error('ERR:', e); }
  finally { conn.end(); }
});
conn.connect({host:'bc108.com', port:22, username:'root', password:'Abcd1234!', readyTimeout:10000});
