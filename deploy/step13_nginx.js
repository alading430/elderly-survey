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
    // 查看当前nginx配置
    console.log('=== Nginx survey config ===');
    const c = await exec('cat /etc/nginx/conf.d/survey.conf 2>/dev/null || cat /etc/nginx/conf.d/default.conf 2>/dev/null || cat /etc/nginx/nginx.conf 2>/dev/null | head -100');
    console.log(c.stdout);
    console.log('\n=== Nginx default conf ===');
    const d = await exec('cat /etc/nginx/sites-enabled/default 2>/dev/null; ls /etc/nginx/conf.d/ 2>/dev/null');
    console.log(d.stdout);
  } catch(e) { console.error('ERR:', e); }
  finally { conn.end(); }
});
conn.connect({host:'bc108.com', port:22, username:'root', password:'Abcd1234!', readyTimeout:10000});
