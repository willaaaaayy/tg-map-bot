# Бот не отвечает - Решение

## Проблема
Бот получает сообщения (видно в логах "Processing message"), но не отвечает.

## Причина
Токен бота не установлен в переменных окружения Docker контейнера.

## Решение

### Шаг 1: Получите токен бота

1. Откройте [@BotFather](https://t.me/BotFather) в Telegram
2. Отправьте `/mybots`
3. Выберите вашего бота
4. Нажмите "API Token"
5. Скопируйте токен (формат: `123456789:ABCdefGHIjklMNOpqrsTUVwxyz`)

### Шаг 2: Установите токен и перезапустите

**Вариант A: Через переменную окружения (рекомендуется)**

```bash
# 1. Установите токен
export TELEGRAM_BOT_TOKEN=ваш_токен_здесь

# 2. Перезапустите контейнер
docker-compose restart app

# 3. Проверьте логи
docker-compose logs app -f
```

**Вариант B: Добавить в docker-compose.yml**

Откройте `docker-compose.yml` и замените строку 28:

```yaml
TELEGRAM_BOT_TOKEN: ваш_токен_здесь  # Замените на реальный токен
```

Затем:
```bash
docker-compose up -d --force-recreate app
```

**Вариант C: Через .env файл**

Создайте файл `.env` в корне проекта:

```bash
TELEGRAM_BOT_TOKEN=ваш_токен_здесь
```

Docker Compose автоматически подхватит переменные из `.env`.

### Шаг 3: Проверьте работу

1. Отправьте `/start` боту в Telegram
2. Смотрите логи:
   ```bash
   docker-compose logs app -f | grep -E "(sendMessage|Processing message)"
   ```
3. Должны увидеть:
   - `Processing message: /start`
   - `Message sent to chat ...`

## Проверка токена

Проверьте, что токен валиден:

```bash
./test-webhook-token.sh ваш_токен
```

## Если всё равно не работает

1. Проверьте логи на ошибки:
   ```bash
   docker-compose logs app --tail=100 | grep -E "(ERROR|Exception|WARN)"
   ```

2. Убедитесь, что webhook настроен:
   ```bash
   ./setup-webhook.sh ваш_токен
   ```

3. Проверьте, что приложение запущено:
   ```bash
   docker-compose ps
   curl http://localhost:8080/webhook/health
   ```

