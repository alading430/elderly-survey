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
    const base = 'http://localhost:8082/survey';
    // Basic auth: admin:Abcd1234! 的Base64
    const b64 = Buffer.from('admin:Abcd1234!').toString('base64');
    console.log('Ping:', (await exec(`curl -s ${base}/api/ping`)).stdout);
    console.log('Me:', (await exec(`curl -s -H "Authorization: Basic ${b64}" ${base}/api/admin/me`)).stdout);
    console.log('Users:', (await exec(`curl -s -H "Authorization: Basic ${b64}" ${base}/api/admin/users`)).stdout.substring(0, 300));
  } catch(e) { console.error('ERR:', e); }
  finally { conn.end(); }
});
conn.connect({host:'bc108.com', port:22, username:'root', password:'Abcd1234!', readyTimeout:10000});
