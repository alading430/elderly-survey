// 先用plink接受hostkey，再运行plink
const { execSync } = require('child_process');

const PLINK = '"D:\\Program Files\\PuTTY\\plink.exe"';

try {
  // 先接受host key
  console.log('Accepting host key...');
  execSync(`echo y | ${PLINK} root@bc108.com ls`, { timeout: 10000, encoding: 'utf8', shell: 'cmd.exe' });
  console.log('Host key accepted!');

  // 再跑一次
  const result = execSync(`${PLINK} -batch -pw Abcd1234! root@bc108.com ls /root/survey/`, { timeout: 15000, encoding: 'utf8', shell: 'cmd.exe' });
  console.log('Result:', result);
} catch (e) {
  console.log('stdout:', e.stdout);
  console.log('stderr:', e.stderr);
  console.log('Error:', e.message);
}
