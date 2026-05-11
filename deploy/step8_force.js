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
    console.log('=== Check port 8082 ===');
    console.log((await exec('lsof -i :8082 2>/dev/null')).stdout);
    console.log('=== Kill ALL ===');
    await exec("fuser -k 8082/tcp 2>/dev/null; sleep 2");
    console.log((await exec('lsof -i :8082 2>/dev/null || echo "port free"')).stdout);
    console.log('=== Launch ===');
    await exec('cd /root/survey && nohup /usr/lib/jvm/java-17-amazon-corretto/bin/java -jar elderly-survey.jar --server.port=8082 --spring.config.additional-location=/opt/elderly-survey/application-prod.properties > app.log 2>&1 & echo $! > app.pid');
    console.log('Launched. Check later.');
  } catch(e) { console.error('ERR:', e); }
  finally { conn.end(); }
});
conn.connect({host:'bc108.com', port:22, username:'root', password:'Abcd1234!', readyTimeout:10000});
