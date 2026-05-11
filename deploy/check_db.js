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
    // 检查是哪个进程锁了数据库
    console.log('=== Processes holding survey files ===');
    const lsof = await exec('lsof /root/survey/data/ 2>/dev/null');
    console.log(lsof.stdout);

    // 检查旧进程
    console.log('\n=== All elderly-survey processes ===');
    const ps = await exec('ps aux | grep -i "elderly" | grep -v grep');
    console.log(ps.stdout);

    // 检查data目录
    console.log('\n=== Data dir ===');
    const ls = await exec('ls -la /root/survey/data/ 2>/dev/null');
    console.log(ls.stdout);

    // 检查配置: JAR里用的是DB配置啥样的
    console.log('\n=== application.properties inside jar ===');
    const cfg = await exec('jar tf /root/survey/elderly-survey.jar | grep application');
    console.log(cfg.stdout);

    // 干脆检查旧进程的数据库路径
    console.log('\n=== Old survey config ===');
    const old = await exec('cat /opt/elderly-survey/application-prod.properties 2>/dev/null');
    console.log(old.stdout);
  } catch(e) { console.error('ERR:', e); }
  finally { conn.end(); }
});
conn.connect({host:'bc108.com', port:22, username:'root', password:'Abcd1234!', readyTimeout:10000});
