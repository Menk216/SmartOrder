const { execFileSync } = require('child_process');
const fs = require('fs');
const path = require('path');

// 1. Đọc .env
const envPath = path.resolve(__dirname, '..', '.env');
const envContent = fs.readFileSync(envPath, 'utf8');
const env = {};

envContent.split('\n').forEach(line => {
  const trimmed = line.trim();
  if (trimmed && !trimmed.startsWith('#') && trimmed.includes('=')) {
    const idx = trimmed.indexOf('=');
    const key = trimmed.slice(0, idx).trim();
    const val = trimmed.slice(idx + 1).trim();
    env[key] = val;
  }
});

console.log('[CONFIG] Đã đọc biến môi trường từ .env thành công!');

const setConfig = (app, vars) => {
  console.log(`\n[HEROKU] Đang nạp biến môi trường cho app: ${app}...`);
  const args = [
    'config:set',
    ...Object.entries(vars)
      .filter(([, v]) => v !== undefined)
      .map(([k, v]) => `${k}=${v}`),
    '--app',
    app,
  ];
  try {
    if (process.platform === 'win32') {
      // Gọi trực tiếp node.exe + client/bin/run của Heroku để tránh cmd.exe tách dấu '&' trong JDBC URL
      const localBin = path.join(process.env.LOCALAPPDATA || '', 'heroku', 'client', 'bin');
      const progBin = path.join('C:', 'Program Files', 'heroku', 'client', 'bin');
      const binDir = fs.existsSync(path.join(localBin, 'node.exe')) ? localBin : progBin;
      const nodeExe = path.join(binDir, 'node.exe');
      const runJs = path.join(binDir, 'run');
      if (fs.existsSync(nodeExe) && fs.existsSync(runJs)) {
        execFileSync(nodeExe, [runJs, ...args], { stdio: 'inherit' });
      } else {
        execFileSync('heroku.cmd', args, { stdio: 'inherit' });
      }
    } else {
      execFileSync('heroku', args, { stdio: 'inherit' });
    }
    console.log(`[HEROKU] Thành công cho ${app}!`);
  } catch (err) {
    console.error(`[HEROKU] Lỗi khi nạp config cho ${app}:`, err.message);
  }
};

// 1. Auth Service
setConfig('bepviet-auth-service', {
  DB_URL: env.AUTH_DB_URL || env.DB_URL,
  DB_USERNAME: env.AUTH_DB_USERNAME || env.DB_USERNAME,
  DB_PASSWORD: env.AUTH_DB_PASSWORD !== undefined ? env.AUTH_DB_PASSWORD : env.DB_PASSWORD,
  DB_DRIVER: env.AUTH_DB_DRIVER || env.DB_DRIVER,
  JWT_SECRET: env.JWT_SECRET,
  GOOGLE_CLIENT_ID: env.GOOGLE_CLIENT_ID,
  EUREKA_CLIENT_ENABLED: 'false',
});

// 2. Catalog Service
setConfig('bepviet-catalog-service', {
  DB_URL: env.CATALOG_DB_URL || env.DB_URL,
  DB_USERNAME: env.CATALOG_DB_USERNAME || env.DB_USERNAME,
  DB_PASSWORD: env.CATALOG_DB_PASSWORD !== undefined ? env.CATALOG_DB_PASSWORD : env.DB_PASSWORD,
  DB_DRIVER: env.CATALOG_DB_DRIVER || env.DB_DRIVER,
  JWT_SECRET: env.JWT_SECRET,
  EUREKA_CLIENT_ENABLED: 'false',
  CLOUDINARY_CLOUD_NAME: env.CLOUDINARY_CLOUD_NAME,
  CLOUDINARY_API_KEY: env.CLOUDINARY_API_KEY,
  CLOUDINARY_API_SECRET: env.CLOUDINARY_API_SECRET,
  CACHE_TYPE: env.CACHE_TYPE || 'redis',
  SPRING_DATA_REDIS_URL: env.SPRING_DATA_REDIS_URL || '',
  REDIS_MENU_TTL: env.REDIS_MENU_TTL || '10m',
});

// 3. Booking Service
setConfig('bepviet-booking-service', {
  DB_URL: env.BOOKING_DB_URL || env.DB_URL,
  DB_USERNAME: env.BOOKING_DB_USERNAME || env.DB_USERNAME,
  DB_PASSWORD: env.BOOKING_DB_PASSWORD !== undefined ? env.BOOKING_DB_PASSWORD : env.DB_PASSWORD,
  DB_DRIVER: env.BOOKING_DB_DRIVER || env.DB_DRIVER,
  JWT_SECRET: env.JWT_SECRET,
  EUREKA_CLIENT_ENABLED: 'false',
  CATALOG_LOAD_BALANCED: 'false',
  CATALOG_SERVICE_URI: 'https://bepviet-catalog-service-525768f2f99c.herokuapp.com',
  VNPAY_TMN_CODE: env.VNPAY_TMN_CODE,
  VNPAY_HASH_SECRET: env.VNPAY_HASH_SECRET,
  VNPAY_PAY_URL: env.VNPAY_PAY_URL,
  VNPAY_RETURN_URL: 'https://smart-order-psi-ecru.vercel.app/payment/vnpay-return',
  MAIL_HOST: env.MAIL_HOST,
  MAIL_PORT: env.MAIL_PORT,
  MAIL_USERNAME: env.MAIL_USERNAME,
  MAIL_PASSWORD: env.MAIL_PASSWORD,
});

// 4. API Gateway Service
setConfig('bepviet-api-gateway', {
  APP_JAR: 'api-gateway/target/api-gateway-1.0.0.jar',
  EUREKA_CLIENT_ENABLED: 'false',
  AUTH_SERVICE_URI: 'https://bepviet-auth-service-9d917df9c554.herokuapp.com',
  CATALOG_SERVICE_URI: 'https://bepviet-catalog-service-525768f2f99c.herokuapp.com',
  BOOKING_SERVICE_URI: 'https://bepviet-booking-service-423e0bd45289.herokuapp.com',
  BOOKING_WS_URI: 'wss://bepviet-booking-service-423e0bd45289.herokuapp.com',
  JWT_SECRET: env.JWT_SECRET,
  SPRING_DATA_REDIS_URL: env.SPRING_DATA_REDIS_URL || '',
  GATEWAY_TRUST_FORWARDED_HEADERS: 'true',
  GATEWAY_ALLOWED_ORIGIN_PATTERNS: 'https://smart-order-psi-ecru.vercel.app,https://smart-order-git-main-zaikamans-projects.vercel.app,https://smart-order-*-zaikamans-projects.vercel.app',
});

console.log('\n[HEROKU] Đã nạp hoàn tất toàn bộ Config Vars cho 4 ứng dụng!');
