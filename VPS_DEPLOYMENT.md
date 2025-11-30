# Деплой на VPS

## Подготовка VPS

### Требования

- Ubuntu 20.04+ или Debian 11+
- Минимум 2GB RAM
- 20GB свободного места
- Открытые порты: 80, 443, 22

### Установка Docker и Docker Compose

```bash
# Обновляем систему
sudo apt update && sudo apt upgrade -y

# Устанавливаем Docker
curl -fsSL https://get.docker.com -o get-docker.sh
sudo sh get-docker.sh

# Добавляем пользователя в группу docker
sudo usermod -aG docker $USER

# Устанавливаем Docker Compose
sudo curl -L "https://github.com/docker/compose/releases/latest/download/docker-compose-$(uname -s)-$(uname -m)" -o /usr/local/bin/docker-compose
sudo chmod +x /usr/local/bin/docker-compose

# Проверяем установку
docker --version
docker-compose --version
```

## Настройка проекта

### 1. Клонирование репозитория

```bash
cd /opt
sudo git clone https://github.com/your-username/tg-map-bot.git
cd tg-map-bot
sudo chown -R $USER:$USER .
```

### 2. Создание файла окружения

Создайте файл `.env` в корне проекта:

```bash
cat > .env << EOF
# Database
DB_HOST=db
DB_PORT=5432
DB_NAME=tg_bot
DB_USER=postgres
DB_PASS=your_strong_password_here

# Telegram Bot
TELEGRAM_BOT_TOKEN=your_bot_token_here

# Application
MAP_URL=https://your-domain.com/map.html
SPRING_PROFILES_ACTIVE=prod

# SSL (для Let's Encrypt)
DOMAIN=your-domain.com
EMAIL=your-email@example.com
EOF
```

**Важно:** Замените:
- `your_strong_password_here` на надежный пароль для PostgreSQL
- `your_bot_token_here` на токен вашего бота
- `your-domain.com` на ваш домен
- `your-email@example.com` на ваш email для Let's Encrypt

### 3. Настройка docker-compose для продакшена

Создайте файл `docker-compose.prod.yml`:

```yaml
version: '3.8'

services:
  db:
    image: postgres:15
    container_name: tg-map-bot-db
    environment:
      POSTGRES_DB: ${DB_NAME}
      POSTGRES_USER: ${DB_USER}
      POSTGRES_PASSWORD: ${DB_PASS}
    volumes:
      - db-data:/var/lib/postgresql/data
      - ./backups:/backups
    restart: unless-stopped
    healthcheck:
      test: ["CMD-SHELL", "pg_isready -U ${DB_USER}"]
      interval: 10s
      timeout: 5s
      retries: 5

  app:
    build: .
    container_name: tg-map-bot-app
    environment:
      DB_HOST: ${DB_HOST}
      DB_PORT: ${DB_PORT}
      DB_NAME: ${DB_NAME}
      DB_USER: ${DB_USER}
      DB_PASS: ${DB_PASS}
      TELEGRAM_BOT_TOKEN: ${TELEGRAM_BOT_TOKEN}
      MAP_URL: ${MAP_URL}
      SPRING_PROFILES_ACTIVE: ${SPRING_PROFILES_ACTIVE}
    depends_on:
      db:
        condition: service_healthy
    restart: unless-stopped
    networks:
      - app-network

  nginx:
    image: nginx:alpine
    container_name: tg-map-bot-nginx
    ports:
      - "80:80"
      - "443:443"
    volumes:
      - ./nginx/nginx.conf:/etc/nginx/nginx.conf:ro
      - ./nginx/conf.d:/etc/nginx/conf.d:ro
      - ./certbot/conf:/etc/letsencrypt:ro
      - ./certbot/www:/var/www/certbot:ro
    depends_on:
      - app
    restart: unless-stopped
    networks:
      - app-network

  certbot:
    image: certbot/certbot
    container_name: tg-map-bot-certbot
    volumes:
      - ./certbot/conf:/etc/letsencrypt:ro
      - ./certbot/www:/var/www/certbot:ro
    entrypoint: "/bin/sh -c 'trap exit TERM; while :; do certbot renew; sleep 12h & wait $${!}; done;'"
    networks:
      - app-network

volumes:
  db-data:

networks:
  app-network:
    driver: bridge
```

## Настройка Nginx

### 1. Создайте директории

```bash
mkdir -p nginx/conf.d certbot/conf certbot/www backups
```

### 2. Создайте `nginx/nginx.conf`

```nginx
user nginx;
worker_processes auto;
error_log /var/log/nginx/error.log warn;
pid /var/run/nginx.pid;

events {
    worker_connections 1024;
}

http {
    include /etc/nginx/mime.types;
    default_type application/octet-stream;

    log_format main '$remote_addr - $remote_user [$time_local] "$request" '
                    '$status $body_bytes_sent "$http_referer" '
                    '"$http_user_agent" "$http_x_forwarded_for"';

    access_log /var/log/nginx/access.log main;

    sendfile on;
    tcp_nopush on;
    tcp_nodelay on;
    keepalive_timeout 65;
    types_hash_max_size 2048;

    gzip on;
    gzip_vary on;
    gzip_proxied any;
    gzip_comp_level 6;
    gzip_types text/plain text/css text/xml text/javascript application/json application/javascript application/xml+rss;

    include /etc/nginx/conf.d/*.conf;
}
```

### 3. Создайте `nginx/conf.d/app.conf`

```nginx
# HTTP -> HTTPS redirect
server {
    listen 80;
    server_name your-domain.com www.your-domain.com;

    location /.well-known/acme-challenge/ {
        root /var/www/certbot;
    }

    location / {
        return 301 https://$host$request_uri;
    }
}

# HTTPS
server {
    listen 443 ssl http2;
    server_name your-domain.com www.your-domain.com;

    ssl_certificate /etc/letsencrypt/live/your-domain.com/fullchain.pem;
    ssl_certificate_key /etc/letsencrypt/live/your-domain.com/privkey.pem;
    
    ssl_protocols TLSv1.2 TLSv1.3;
    ssl_ciphers HIGH:!aNULL:!MD5;
    ssl_prefer_server_ciphers on;

    # Security headers
    add_header X-Frame-Options "SAMEORIGIN" always;
    add_header X-Content-Type-Options "nosniff" always;
    add_header X-XSS-Protection "1; mode=block" always;

    # Proxy to Spring Boot app
    location / {
        proxy_pass http://app:8080;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto $scheme;
        
        # WebSocket support (если понадобится)
        proxy_http_version 1.1;
        proxy_set_header Upgrade $http_upgrade;
        proxy_set_header Connection "upgrade";
    }
}
```

**Важно:** Замените `your-domain.com` на ваш домен.

## Получение SSL сертификата

### 1. Временно измените nginx для получения сертификата

Создайте `nginx/conf.d/app-init.conf`:

```nginx
server {
    listen 80;
    server_name your-domain.com www.your-domain.com;

    location /.well-known/acme-challenge/ {
        root /var/www/certbot;
    }

    location / {
        proxy_pass http://app:8080;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
    }
}
```

### 2. Запустите контейнеры

```bash
docker-compose -f docker-compose.prod.yml up -d
```

### 3. Получите сертификат

```bash
docker-compose -f docker-compose.prod.yml run --rm certbot certonly \
  --webroot \
  --webroot-path=/var/www/certbot \
  --email your-email@example.com \
  --agree-tos \
  --no-eff-email \
  -d your-domain.com \
  -d www.your-domain.com
```

### 4. Замените конфигурацию nginx

Удалите `nginx/conf.d/app-init.conf` и используйте `nginx/conf.d/app.conf` с SSL.

### 5. Перезапустите nginx

```bash
docker-compose -f docker-compose.prod.yml restart nginx
```

## Автоматический backup базы данных

Создайте скрипт `scripts/backup.sh`:

```bash
#!/bin/bash
BACKUP_DIR="/opt/tg-map-bot/backups"
DATE=$(date +%Y%m%d_%H%M%S)
BACKUP_FILE="$BACKUP_DIR/backup_$DATE.sql"

docker-compose -f docker-compose.prod.yml exec -T db pg_dump -U postgres tg_bot > $BACKUP_FILE

# Сжимаем backup
gzip $BACKUP_FILE

# Удаляем старые backup (старше 7 дней)
find $BACKUP_DIR -name "backup_*.sql.gz" -mtime +7 -delete

echo "Backup created: $BACKUP_FILE.gz"
```

Сделайте скрипт исполняемым:

```bash
chmod +x scripts/backup.sh
```

Добавьте в crontab (ежедневный backup в 3:00):

```bash
crontab -e
# Добавьте строку:
0 3 * * * /opt/tg-map-bot/scripts/backup.sh
```

## Автоматический деплой через GitHub Actions

Создайте `.github/workflows/deploy.yml`:

```yaml
name: Deploy to VPS

on:
  push:
    branches: [ main, master ]

jobs:
  deploy:
    runs-on: ubuntu-latest
    
    steps:
    - uses: actions/checkout@v4
    
    - name: Deploy to VPS
      uses: appleboy/ssh-action@master
      with:
        host: ${{ secrets.VPS_HOST }}
        username: ${{ secrets.VPS_USER }}
        key: ${{ secrets.VPS_SSH_KEY }}
        script: |
          cd /opt/tg-map-bot
          git pull origin main
          docker-compose -f docker-compose.prod.yml build
          docker-compose -f docker-compose.prod.yml up -d
          docker-compose -f docker-compose.prod.yml exec -T db pg_dump -U postgres tg_bot > /tmp/pre_deploy_backup.sql
```

**Настройте Secrets в GitHub:**
- `VPS_HOST` - IP адрес или домен VPS
- `VPS_USER` - пользователь для SSH (обычно `root` или ваш пользователь)
- `VPS_SSH_KEY` - приватный SSH ключ для доступа к VPS

## Мониторинг

### Проверка статуса

```bash
# Статус контейнеров
docker-compose -f docker-compose.prod.yml ps

# Логи приложения
docker-compose -f docker-compose.prod.yml logs app -f

# Логи базы данных
docker-compose -f docker-compose.prod.yml logs db -f

# Использование ресурсов
docker stats
```

### Health check

```bash
# Проверка здоровья приложения
curl https://your-domain.com/webhook/health

# Проверка API
curl https://your-domain.com/api/markers
```

## Обновление приложения

```bash
cd /opt/tg-map-bot

# Создайте backup перед обновлением
./scripts/backup.sh

# Обновите код
git pull origin main

# Пересоберите и перезапустите
docker-compose -f docker-compose.prod.yml build
docker-compose -f docker-compose.prod.yml up -d

# Проверьте логи
docker-compose -f docker-compose.prod.yml logs app -f
```

## Восстановление из backup

```bash
# Остановите приложение
docker-compose -f docker-compose.prod.yml stop app

# Восстановите базу данных
gunzip < backups/backup_YYYYMMDD_HHMMSS.sql.gz | \
  docker-compose -f docker-compose.prod.yml exec -T db psql -U postgres tg_bot

# Запустите приложение
docker-compose -f docker-compose.prod.yml start app
```

## Безопасность

1. **Firewall:**
   ```bash
   sudo ufw allow 22/tcp
   sudo ufw allow 80/tcp
   sudo ufw allow 443/tcp
   sudo ufw enable
   ```

2. **SSH ключи:** Используйте SSH ключи вместо паролей

3. **Регулярные обновления:**
   ```bash
   sudo apt update && sudo apt upgrade -y
   ```

4. **Мониторинг логов:** Регулярно проверяйте логи на подозрительную активность

## Troubleshooting

### Приложение не запускается

```bash
# Проверьте логи
docker-compose -f docker-compose.prod.yml logs app

# Проверьте переменные окружения
docker-compose -f docker-compose.prod.yml config
```

### Проблемы с SSL

```bash
# Проверьте сертификат
docker-compose -f docker-compose.prod.yml exec certbot certbot certificates

# Обновите сертификат вручную
docker-compose -f docker-compose.prod.yml run --rm certbot renew
```

### Проблемы с базой данных

```bash
# Проверьте подключение
docker-compose -f docker-compose.prod.yml exec db psql -U postgres -d tg_bot -c "SELECT 1;"

# Проверьте миграции
docker-compose -f docker-compose.prod.yml logs app | grep -i flyway
```

