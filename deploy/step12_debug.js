const {Client} = require('ssh2');
const conn = new Client();
const timers = require('timers/promises');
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
    console.log('=== Port 8082 ===');
    const lsof = await exec('lsof -i :8082 2>/dev/null');
    console.log(lsof.stdout || 'nothing on 8082');
    
    console.log('\n=== Log tail ===');
    console.log((await exec('tail -20 /root/survey/app.log')).stdout);
    
    // 试不带/survey前缀
    console.log('\n=== API test ===');
    const b64 = Buffer.from('admin:Abcd1234!').toString('base64');
    for (const path of ['/api/ping', '/survey/api/ping', '/api/admin/me']) {
      const r = await exec(`curl -s -H "Authorization: Basic ${b64}" http://localhost:8082${path}`);
      console.log(`${path}:`, r.stdout.substring(0, 100));
    }
  } catch(e) { console.error('ERR:', e); }
  finally { conn.end(); }
});
conn.connect({host:'bc108.com', port:22, username:'root', password:'Abcd1234!', readyTimeout:10000});
