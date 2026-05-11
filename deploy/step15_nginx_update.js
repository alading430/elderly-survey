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
    // 先备份 + 修改nginx配置
    console.log('=== Backup and update nginx ===');
    const backup = await exec('cp /etc/nginx/conf.d/bc108.conf /etc/nginx/conf.d/bc108.conf.bak3 && echo "backup done"');
    console.log(backup.stdout);
    
    // 写入新配置 - 关键是更新前端路径+API路径
    const content = `# 重定向和证书管理
server {
    listen 80;
    server_name bc108.com www.bc108.com;
    return 301 https://\$host\$request_uri;
}
server {
    listen 443 ssl;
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
        try_files \$uri \$uri/ /openclaw/index.html;
    }
    location /survey/ {
        charset utf-8;
        alias /usr/share/nginx/html/survey/;
        index index.html;
        try_files \$uri \$uri/ /survey/index.html;
        location ~* \\.(js|css|png|jpg|jpeg|gif|ico|svg|woff2?)$ {
            expires 30d;
            add_header Cache-Control "public, immutable";
        }
    }
    location /survey/api/ {
        rewrite ^/survey/api/(.*)$ /api/\$1 break;
        proxy_pass http://127.0.0.1:8082;
        proxy_set_header Host \$host;
        proxy_set_header X-Real-IP \$remote_addr;
        proxy_set_header X-Forwarded-For \$proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto \$scheme;
        proxy_http_version 1.1;
        proxy_set_header Upgrade \$http_upgrade;
        proxy_set_header Connection "upgrade";
        proxy_connect_timeout 60s;
        proxy_read_timeout 60s;
        proxy_send_timeout 60s;
    }
    location /gxj/ {
        alias /usr/share/nginx/html/gxj/;
        try_files \$uri \$uri/ =404;
    }
    location /dts/ {
        alias /usr/share/nginx/html/dts/;
        try_files \$uri \$uri/ =404;
    }
    location /tinymce/ {
        rewrite ^/tinymce/(.*)$ /1/your-api-key-here/tinymce/\$1 break;
        proxy_pass https://cdn.tiny.cloud/;
        proxy_set_header Host cdn.tiny.cloud;
        proxy_set_header X-Forwarded-Proto \$scheme;
        proxy_hide_header Strict-Transport-Security;
        proxy_hide_header Content-Security-Policy;
        add_header Content-Security-Policy "default-src 'self' https: data: blob: 'unsafe-inline' 'unsafe-eval'";
        proxy_cache tinymce_cache;
        proxy_cache_valid 200 30d;
        proxy_cache_use_stale error timeout updating;
    }
    location /api {
        proxy_pass http://localhost:7080;
        proxy_set_header Host \$host;
        proxy_set_header X-Real-IP \$remote_addr;
        proxy_set_header X-Forwarded-For \$proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto \$scheme;
    }
}
server {
    listen 8122 ssl;
    server_name bc108.com;
    ssl_certificate /etc/letsencrypt/live/bc108.com/fullchain.pem;
    ssl_certificate_key /etc/letsencrypt/live/bc108.com/privkey.pem;
    ssl_protocols TLSv1.2 TLSv1.3;
    ssl_ciphers HIGH:!aNULL:!MD5;
    location / {
        proxy_pass http://localhost:8112;
        proxy_set_header Host \$host;
        proxy_set_header X-Real-IP \$remote_addr;
        proxy_set_header X-Forwarded-For \$proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto \$scheme;
    }
    add_header Strict-Transport-Security "max-age=63072000" always;
    add_header X-Frame-Options "DENY" always;
    add_header X-Content-Type-Options "nosniff" always;
}
server {
    listen 8183 ssl;
    server_name bc108.com;
    client_max_body_size 100m;
    ssl_certificate /etc/letsencrypt/live/bc108.com/fullchain.pem;
    ssl_certificate_key /etc/letsencrypt/live/bc108.com/privkey.pem;
    ssl_protocols TLSv1.2 TLSv1.3;
    ssl_ciphers HIGH:!aNULL:!MD5;
    location / {
        if (\$request_method = 'OPTIONS') {
            add_header 'Access-Control-Allow-Origin' '\$cors_origin';
            add_header 'Access-Control-Allow-Methods' 'GET, POST, OPTIONS';
            add_header 'Access-Control-Allow-Headers' 'Content-Type,Authorization,x-dts-admin-token';
            add_header 'Access-Control-Max-Age' 1728000;
            return 204;
        }
        proxy_pass http://localhost:8083;
        proxy_set_header Host \$host;
        proxy_set_header X-Real-IP \$remote_addr;
        proxy_set_header X-Forwarded-For \$proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto \$scheme;
        add_header 'Access-Control-Allow-Origin' 'https://bc108.com' always;
        add_header 'Access-Control-Allow-Credentials' 'true' always;
    }
}
server {
    listen 8180 ssl;
    server_name bc108.com;
    ssl_certificate /etc/letsencrypt/live/bc108.com/fullchain.pem;
    ssl_certificate_key /etc/letsencrypt/live/bc108.com/privkey.pem;
    ssl_protocols TLSv1.2 TLSv1.3;
    ssl_ciphers HIGH:!aNULL:!MD5;
    location / {
        proxy_pass http://localhost:8080;
        proxy_set_header Host \$host;
        proxy_set_header X-Real-IP \$remote_addr;
        proxy_set_header X-Forwarded-For \$proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto \$scheme;
    }
    add_header Strict-Transport-Security "max-age=63072000" always;
    add_header X-Frame-Options "DENY" always;
    add_header X-Content-Type-Options "nosniff" always;
}`;

    await exec(`cat > /etc/nginx/conf.d/bc108.conf << 'NGINXEOF'
${content}
NGINXEOF`);
    console.log('Config written');
    
    // 检查前端文件位置
    console.log('\n=== Check frontend files ===');
    console.log((await exec('ls /usr/share/nginx/html/survey/index.html 2>/dev/null && echo "EXISTS" || echo "NOT FOUND"')).stdout);
    
    // Reload nginx
    const nginx = await exec('nginx -t 2>&1');
    console.log('nginx -t:', nginx.stdout, nginx.stderr);
    const reload = await exec('nginx -s reload 2>&1');
    console.log('reload:', reload.stdout, reload.stderr);
  } catch(e) { console.error('ERR:', e); }
  finally { conn.end(); }
});
conn.connect({host:'bc108.com', port:22, username:'root', password:'Abcd1234!', readyTimeout:10000});
