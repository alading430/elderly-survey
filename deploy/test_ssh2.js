// 使用SSH（通过cmd执行，因为已知known_hosts已有记录）
const { execSync } = require('child_process');

const SSH_PASS = 'Abcd1234!';

function ssh(cmd) {
  // 用 sshpass 如果可用，否则用 plink
  // 先用 plink（-pw 参数直接传密码）
  const plink = '"D:\\Program Files\\PuTTY\\plink.exe"';
  try {
    const out = execSync(
      `${plink} -batch -pw ${SSH_PASS} root@bc108.com "${cmd.replace(/"/g, '\\"')}"`,
      { timeout: 30000, encoding: 'utf8', shell: 'cmd.exe' }
    ).trim();
    return out;
  } catch (e) {
    console.error('SSH Error:', e.stderr || e.message);
    throw e;
  }
}

// 测试连接
try {
  const result = ssh('ls /root/survey/');
  console.log('Connected!');
  console.log(result);
} catch (e) {
  console.log('Trying to accept host key first...');
  // 可能需要先接受host key
  execSync(`echo y | ${'"D:\\Program Files\\PuTTY\\plink.exe"'} root@bc108.com ls`, { timeout: 15000, shell: 'cmd.exe' });
  const result = ssh('ls /root/survey/');
  console.log(result);
}
