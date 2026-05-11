const {Client} = require('ssh2');
const fs = require('fs');
const path = require('path');
const conn = new Client();

function exec(cmd) {
  return new Promise((res, rej) => {
    conn.exec(cmd, (e, s) => {
      if (e) return rej(e);
      let out='', err='';
      s.on('data', d => out += d);
      s.stderr.on('data', d => err += d);
      s.on('close', () => res(out.trim() || err.trim()));
    });
  });
}

function put(local, remote) {
  return new Promise((res, rej) => {
    conn.sftp((e, sftp) => {
      if (e) return rej(e);
      sftp.fastPut(fs.realpathSync(local), remote, e => e ? rej(e) : res());
    });
  });
}

conn.on('ready', async () => {
  try {
    console.log('Connected!');
    console.log('Uploading dist.zip...');
    const zipPath = 'D:\\Work\\鹤网软件\\xhy\\elderly-survey\\frontend\\dist.zip';
    await put(zipPath, '/root/survey/dist.zip');
    console.log('dist.zip uploaded');
    console.log(await exec('unzip -o /root/survey/dist.zip -d /usr/share/nginx/html/survey/ && echo "OK"'));
    console.log(await exec('nginx -s reload && echo "reloaded"'));
    console.log('--- Verify ---');
    console.log('ping:', await exec('curl -s http://localhost:8082/api/ping'));
    console.log('auth:', await exec('curl -s -u admin:Abcd1234! http://localhost:8082/api/admin/me'));
    console.log('\\n=== DONE ===');
  } catch(e) {
    console.error('FAILED:', e);
  } finally {
    conn.end();
  }
});

conn.connect({host:'bc108.com', port:22, username:'root', password:'Abcd1234!', readyTimeout:10000});
