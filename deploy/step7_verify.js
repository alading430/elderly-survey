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
    console.log('=== Status ===');
    const ps = await exec('ps aux | grep "elderly-survey" | grep -v grep');
    console.log(ps.stdout);
    console.log('Log:', (await exec('tail -15 /root/survey/app.log')).stdout);
    const ping = await exec('curl -s http://localhost:8082/api/ping');
    console.log('Ping:', ping.stdout.substring(0, 100));
    const me = await exec('curl -s -u admin:Abcd1234! http://localhost:8082/api/admin/me');
    console.log('Auth(/me):', me.stdout.substring(0, 300));
  } catch(e) { console.error('ERR:', e); }
  finally { conn.end(); }
});
conn.connect({host:'bc108.com', port:22, username:'root', password:'Abcd1234!', readyTimeout:10000});
