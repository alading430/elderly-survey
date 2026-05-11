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
    console.log('=== Start server with MySQL ===');
    // nohup不需要等待输出
    await exec('cd /root/survey && nohup /usr/lib/jvm/java-17-amazon-corretto/bin/java -jar elderly-survey.jar --server.port=8082 --spring.config.additional-location=/opt/elderly-survey/application-prod.properties > app.log 2>&1 & echo $! > app.pid');
    console.log('Launch command sent');
    conn.end();
  } catch(e) { console.error('ERR:', e); conn.end(); }
});
conn.connect({host:'bc108.com', port:22, username:'root', password:'Abcd1234!', readyTimeout:10000});
