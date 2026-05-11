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
    await exec('cd /root/survey && nohup /usr/lib/jvm/java-17-amazon-corretto/bin/java -jar elderly-survey.jar --server.port=8082 > app.log 2>&1 & echo $! > app.pid');
    console.log('Started. Waiting...');
    await require('timers/promises').setTimeout(5000);
    console.log('PID:', (await exec('cat /root/survey/app.pid')).stdout);
    const log = (await exec('tail -20 /root/survey/app.log'));
    console.log('Log:', log.stdout);
    if (log.stderr) console.error('LogErr:', log.stderr);
    const ping = (await exec('curl -s http://localhost:8082/api/ping'));
    console.log('Ping:', ping.stdout);
    if (ping.stderr) console.error('PingErr:', ping.stderr);
    console.log('\n=== DONE ===');
  } catch(e) { console.error('ERR:', e); }
  finally { conn.end(); }
});
conn.connect({host:'bc108.com', port:22, username:'root', password:'Abcd1234!', readyTimeout:10000});
