# Быстрый старт - Настройка токена

## Проблема: Бот не отвечает

Если бот получает сообщения, но не отвечает, скорее всего не установлен токен.

## Решение

### Вариант 1: Через переменную окружения (рекомендуется)

```bash
# 1. Установите токен
export TELEGRAM_BOT_TOKEN=ваш_токен_здесь

# 2. Перезапустите контейнер
docker-compose restart app

# 3. Проверьте логи
docker-compose logs app -f
```

### Вариант 2: Добавить в docker-compose.yml напрямую

Отредактируйте `docker-compose.yml`:

```yaml
app:
  environment:
    TELEGRAM_BOT_TOKEN: ваш_токен_здесь  # Добавьте токен здесь
```

Затем:
```bash
docker-compose up -d --force-recreate app
```

### Вариант 3: Через .env файл

Создайте файл `.env` в корне проекта:

```bash
TELEGRAM_BOT_TOKEN=ваш_токен_здесь
```

Docker Compose автоматически подхватит переменные из `.env`.

## Проверка работы

1. Отправьте `/start` боту в Telegram
2. Проверьте логи:
   ```bash
   docker-compose logs app -f | grep -E "(sendMessage|Processing message)"
   ```
3. Должны увидеть:
   - "Processing message: /start"
   - "Message sent to chat ..."

## Если токен не работает

Проверьте токен:
```bash
./test-webhook-token.sh ваш_токен
```

Если токен невалиден:
1. Откройте @BotFather в Telegram
2. Отправьте `/mybots`
3. Выберите бота
4. Нажмите "API Token"
5. Скопируйте новый токен

