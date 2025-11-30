# Telegram Map Bot

Telegram бот для сбора и отображения маркеров на карте.

## Описание

Бот принимает сообщения через webhook, парсит их по правилам из `rules.json`, извлекает информацию о локациях и сохраняет маркеры в PostgreSQL. Маркеры можно просматривать через веб-интерфейс с картой.

## Технологии

- Java 21
- Spring Boot 4.0
- PostgreSQL 15
- Flyway (миграции БД)
- Docker & Docker Compose
- Leaflet (для карты)

## Быстрый старт

### Предварительные требования

- Java 21 (OpenJDK)
- Maven 3.8+
- Docker & Docker Compose
- Telegram Bot Token (получить у [@BotFather](https://t.me/BotFather))

### Локальная разработка

1. **Клонируйте репозиторий:**
   ```bash
   git clone <your-repo-url>
   cd tg-map-bot
   ```

2. **Настройте переменные окружения:**
   ```bash
   export TELEGRAM_BOT_TOKEN=your_bot_token_here
   ```

3. **Запустите через Docker Compose:**
   ```bash
   docker-compose up --build
   ```

   Или локально с Maven:
   ```bash
   # Запустите PostgreSQL отдельно
   docker-compose up db -d
   
   # Запустите приложение
   mvn spring-boot:run
   ```
   
   **Примечание:** Если Maven не установлен, установите через:
   ```bash
   brew install maven
   ```

4. **Настройте webhook для Telegram бота:**
   
   **Автоматическая настройка (рекомендуется):**
   ```bash
   export TELEGRAM_BOT_TOKEN=your_bot_token_here
   ./setup-webhook.sh
   ```
   
   **Ручная настройка:**
   ```bash
   # Установите токен
   export TELEGRAM_BOT_TOKEN=your_bot_token_here
   
   # Запустите ngrok в отдельном терминале
   ngrok http 8080
   
   # Скопируйте полученный URL (например: https://abc123.ngrok.io)
   # Установите webhook
   curl -X POST "https://api.telegram.org/bot${TELEGRAM_BOT_TOKEN}/setWebhook?url=https://abc123.ngrok.io/webhook/telegram"
   ```
   
   **Для продакшена:**
   ```bash
   curl -X POST "https://api.telegram.org/bot<YOUR_BOT_TOKEN>/setWebhook?url=https://your-domain.com/webhook/telegram"
   ```

5. **Откройте карту:**
   - Локально: http://localhost:8080/map.html
   - API маркеров: http://localhost:8080/api/markers

## Структура проекта

```
tg-map-bot/
├── src/
│   ├── main/
│   │   ├── java/
│   │   │   └── com/willaaaaayy/tg_map_bot/
│   │   │       ├── controller/     # REST контроллеры
│   │   │       ├── model/          # JPA сущности
│   │   │       ├── repository/     # JPA репозитории
│   │   │       └── service/         # Бизнес-логика
│   │   └── resources/
│   │       ├── application.yaml     # Конфигурация
│   │       ├── rules.json           # Правила парсинга
│   │       ├── db/migration/        # Flyway миграции
│   │       └── static/              # Статические файлы (HTML)
│   └── test/
├── docker-compose.yml
├── Dockerfile
└── pom.xml
```

## Правила парсинга (rules.json)

Файл `rules.json` содержит:
- **aliases**: алиасы локаций с координатами
- **patterns**: регулярные выражения для извлечения статуса и заметок

Пример:
```json
{
  "aliases": {
    "монах": {
      "coords": [51.533, 46.034],
      "fuzzy": 0.75
    }
  },
  "patterns": [
    {
      "regex": "(\\bчисто\\b)",
      "attribute": "status",
      "value": "clean"
    }
  ]
}
```

## API Endpoints

- `POST /webhook/telegram` - Webhook для Telegram
- `GET /api/markers` - Получить все маркеры
- `GET /api/markers/{id}` - Получить маркер по ID
- `GET /webhook/health` - Health check
- `GET /map.html` - Веб-интерфейс с картой

## Разработка

### Запуск тестов
```bash
mvn test
```

### Сборка JAR
```bash
mvn clean package
```

### Запуск приложения
```bash
java -jar target/tg-map-bot-0.0.1-SNAPSHOT.jar
```

## Следующие шаги (план развития)

1. ✅ **Сессия A**: MVP с базовым парсингом и картой
2. **Сессия B**: Улучшение парсинга + fuzzy matching
3. **Сессия C**: Система репутации (спасибо)
4. **Сессия D**: Интеграция Yandex Geocoder
5. **Сессия E**: Микросервисы + n8n
6. **Сессия F**: Тесты, безопасность, мониторинг

## Лицензия

MIT

