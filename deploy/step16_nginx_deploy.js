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

// 构建nginx配置文本
const nginxConfig = `
# 重定向
server {
    listen 80;
    server_name bc108.com www.bc108.com;
    return 301 https://$host$request_uri;
}

server {
    listen 443 ssl http2;
    server_name bc108.com www.bc108.com;
    ssl_certificate /etc/letsencrypt/live/bc108.com/fullchain.pem;
    ssl_certificate_key /etc/letsencrypt/live/bc108.com/privkey.pem;
    include /etc/letsencrypt/options-ssl-nginx.conf;
    ssl_dhparam /etc/letsencrypt/ssl-dhparams.pem;
    root /usr/share/nginx/html;
    index index.html;
    autoindex off;

    location /openclaw/ {
        charset utf-8;
        alias /usr/share/nginx/html/openclaw/;
        index index.html;
        try_files $uri $uri/ /openclaw/index.html;
    }

    # 调研系统 - 前端（新版）
    location /survey/ {
        charset utf-8;
        alias /usr/share/nginx/html/survey/;
        index index.html;
        try_files $uri $uri/ /survey/index.html;
        location ~* \\.(js|css|png|jpg|jpeg|gif|ico|svg|woff2?)$ {
            expires 30d;
            add_header Cache-Control "public, immutable";
        }
    }

    # 调研系统 - 后端API
    location /survey/api/ {
        rewrite ^/survey/api/(.*)$ /api/$1 break;
        proxy_pass http://127.0.0.1:8082;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto $scheme;
        proxy_http_version 1.1;
        proxy_set_header Upgrade $http_upgrade;
        proxy_set_header Connection "upgrade";
        proxy_connect_timeout 60s;
        proxy_read_timeout 60s;
        proxy_send_timeout 60s;
    }

    location /gxj/ {
        alias /usr/share/nginx/html/gxj/;
        try_files $uri $uri/ =404;
    }
    location /dts/ {
        alias /usr/share/nginx/html/dts/;
        try_files $uri $uri/ =404;
    }
    location /tinymce/ {
        rewrite ^/tinymce/(.*)$ /1/your-api-key-here/tinymce/$1 break;
        proxy_pass https://cdn.tiny.cloud/;
        proxy_set_header Host cdn.tiny.cloud;
        proxy_set_header X-Forwarded-Proto $scheme;
        proxy_hide_header Strict-Transport-Security;
        proxy_hide_header Content-Security-Policy;
        add_header Content-Security-Policy "default-src 'self' https: data: blob: 'unsafe-inline' 'unsafe-eval'";
        proxy_cache tinymce_cache;
        proxy_cache_valid 200 30d;
        proxy_cache_use_stale error timeout updating;
    }
    location /api {
        proxy_pass http://localhost:7080;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto $scheme;
    }
}
`.trim();

conn.on('ready', async () => {
  try {
    console.log('=== Backup old config ===');
    await exec('cp /etc/nginx/conf.d/bc108.conf /etc/nginx/conf.d/bc108.conf.bak3');
    console.log('Backup done');
    
    // 用echo方式写入（一行一行处理太麻烦，用python写）
    console.log('=== Write config via python ===');
    // 把配置base64编码后传过去
    const b64 = Buffer.from(nginxConfig).toString('base64');
    await exec(`echo ${b64} | base64 -d > /etc/nginx/conf.d/bc108.conf`);
    
    // 验证
    console.log('=== Test nginx ===');
    console.log((await exec('nginx -t')).stdout || (await exec('nginx -t 2>&1')).stderr);
    
    console.log('\n=== Reload ===');
    console.log((await exec('nginx -s reload')).stdout);
    
    // 最终验证 - 从外网测
    console.log('\n=== External test ===');
    const b = Buffer.from('admin:Abcd1234!').toString('base64');
    console.log('Ping:', (await exec('curl -s https://bc108.com/survey/api/ping')).stdout.substring(0,100));
    console.log('Me:', (await exec(`curl -s -H "Authorization: Basic ${b}" https://bc108.com/survey/api/admin/me`)).stdout.substring(0,200));
    console.log('Frontend:', (await exec('curl -s https://bc108.com/survey/ | head -5')).stdout);
  } catch(e) { console.error('ERR:', e); }
  finally { conn.end(); }
});
conn.connect({host:'bc108.com', port:22, username:'root', password:'Abcd1234!', readyTimeout:10000});
