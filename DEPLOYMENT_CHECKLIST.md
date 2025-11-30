# Чеклист для деплоя на VPS

## Перед деплоем

### 1. Подготовка VPS
- [ ] Создан VPS сервер (Ubuntu 20.04+ или Debian 11+)
- [ ] Установлен Docker и Docker Compose
- [ ] Настроен firewall (открыты порты 22, 80, 443)
- [ ] Настроен SSH доступ с ключами

### 2. Настройка домена
- [ ] Зарегистрирован домен
- [ ] Настроены DNS записи (A запись указывает на IP VPS)
- [ ] Проверено, что домен резолвится: `ping your-domain.com`

### 3. Подготовка проекта
- [ ] Клонирован репозиторий на VPS: `/opt/tg-map-bot`
- [ ] Создан файл `.env` с правильными значениями
- [ ] Настроены все переменные окружения

### 4. Настройка GitHub Secrets
- [ ] `VPS_HOST` - IP адрес или домен VPS
- [ ] `VPS_USER` - пользователь для SSH (обычно `root` или ваш пользователь)
- [ ] `VPS_SSH_KEY` - приватный SSH ключ для доступа к VPS

## Деплой

### 1. Первоначальная настройка
- [ ] Созданы директории: `nginx/conf.d`, `certbot/conf`, `certbot/www`, `backups`
- [ ] Настроен `nginx/nginx.conf` и `nginx/conf.d/app.conf`
- [ ] Заменены все `your-domain.com` на реальный домен

### 2. Получение SSL сертификата
- [ ] Запущены контейнеры: `docker-compose -f docker-compose.prod.yml up -d`
- [ ] Получен SSL сертификат через certbot
- [ ] Проверено, что HTTPS работает

### 3. Настройка webhook
- [ ] Настроен webhook Telegram на `https://your-domain.com/webhook/telegram`
- [ ] Проверено, что бот получает сообщения

### 4. Настройка автоматизации
- [ ] Настроен cron для ежедневного backup
- [ ] Проверен GitHub Actions workflow для автоматического деплоя
- [ ] Протестирован деплой через GitHub Actions

## После деплоя

### 1. Проверка работы
- [ ] Приложение доступно по HTTPS
- [ ] API endpoints работают: `/api/markers`, `/api/cities`
- [ ] Карта доступна: `/map.html`
- [ ] Webhook работает: бот отвечает на сообщения
- [ ] База данных работает: маркеры сохраняются

### 2. Мониторинг
- [ ] Настроен мониторинг логов
- [ ] Настроены алерты (опционально)
- [ ] Проверено использование ресурсов

### 3. Безопасность
- [ ] Проверен firewall
- [ ] Проверены права доступа к файлам
- [ ] Проверены логи на подозрительную активность
- [ ] Настроены регулярные обновления системы

## Регулярное обслуживание

### Еженедельно
- [ ] Проверка логов на ошибки
- [ ] Проверка использования дискового пространства
- [ ] Проверка backup'ов

### Ежемесячно
- [ ] Обновление системы: `sudo apt update && sudo apt upgrade`
- [ ] Обновление Docker образов
- [ ] Проверка SSL сертификата (автоматически обновляется certbot)

### При необходимости
- [ ] Восстановление из backup
- [ ] Масштабирование (если нужно)
- [ ] Обновление приложения

## Полезные команды

```bash
# Статус контейнеров
docker-compose -f docker-compose.prod.yml ps

# Логи приложения
docker-compose -f docker-compose.prod.yml logs app -f

# Перезапуск приложения
docker-compose -f docker-compose.prod.yml restart app

# Создание backup
./scripts/backup.sh

# Обновление приложения
./scripts/deploy.sh

# Проверка здоровья
curl https://your-domain.com/webhook/health
```

## Troubleshooting

### Приложение не запускается
1. Проверьте логи: `docker-compose -f docker-compose.prod.yml logs app`
2. Проверьте переменные окружения: `docker-compose -f docker-compose.prod.yml config`
3. Проверьте подключение к базе данных

### Проблемы с SSL
1. Проверьте сертификат: `docker-compose -f docker-compose.prod.yml exec certbot certbot certificates`
2. Обновите сертификат: `docker-compose -f docker-compose.prod.yml run --rm certbot renew`

### Проблемы с базой данных
1. Проверьте подключение: `docker-compose -f docker-compose.prod.yml exec db psql -U postgres -d tg_bot`
2. Проверьте миграции в логах приложения

