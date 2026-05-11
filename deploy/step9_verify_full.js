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
    // 用/survey路径前缀
    console.log('Ping:', (await exec('curl -s http://localhost:8082/survey/api/ping')).stdout.substring(0, 100));
    console.log('Me:', (await exec('curl -s -u admin:Abcd1234! http://localhost:8082/survey/api/admin/me')).stdout.substring(0, 300));
    console.log('Surveys:', (await exec('curl -s http://localhost:8082/survey/api/surveys')).stdout.substring(0, 300));
  } catch(e) { console.error('ERR:', e); }
  finally { conn.end(); }
});
conn.connect({host:'bc108.com', port:22, username:'root', password:'Abcd1234!', readyTimeout:10000});
