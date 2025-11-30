# Настройка Yandex Geocoder

## Получение API ключа

1. Перейдите на [Yandex Cloud Console](https://console.cloud.yandex.ru/)
2. Создайте аккаунт или войдите в существующий
3. Создайте новый каталог (или используйте существующий)
4. Перейдите в раздел "API-ключи"
5. Создайте новый API-ключ для сервиса "Geocoder API"
6. Скопируйте ключ (он будет в формате: `xxxxxxxx-xxxx-xxxx-xxxx-xxxxxxxxxxxx`)

## Настройка в приложении

### Способ 1: Через переменные окружения

```bash
export YANDEX_GEOCODER_API_KEY=ваш_ключ_здесь
export YANDEX_GEOCODER_ENABLED=true
```

### Способ 2: В docker-compose.yml

Добавьте в секцию `environment`:

```yaml
environment:
  YANDEX_GEOCODER_API_KEY: ваш_ключ_здесь
  YANDEX_GEOCODER_ENABLED: "true"
```

### Способ 3: В application.yaml

```yaml
yandex:
  geocoder:
    api-key: ваш_ключ_здесь
    enabled: true
```

## Проверка работы

После настройки API ключа:

1. Перезапустите приложение:
   ```bash
   docker-compose restart app
   ```

2. Отправьте боту адрес, например: "Вольская Посадского, Саратов"

3. Проверьте логи:
   ```bash
   docker-compose logs app | grep -i "yandex"
   ```

Должны увидеть:
```
Yandex Geocoder found: 'Вольская Посадского' -> (51.533, 46.034)
```

## Как это работает

1. Бот получает сообщение с адресом
2. Сначала проверяет алиасы из `rules.json`
3. Затем проверяет обученные локации
4. Если не найдено, использует Yandex Geocoder API
5. Результат сохраняется в обученные локации для кеширования
6. В следующий раз адрес будет найден из кеша без запроса к API

## Лимиты и тарифы

Yandex Geocoder API имеет бесплатный лимит:
- **Бесплатный тариф**: до 25,000 запросов в день
- **Платный тариф**: от 0.5₽ за 1000 запросов

Для большинства случаев бесплатного лимита достаточно.

## Отключение Yandex Geocoder

Если нужно временно отключить:

```bash
export YANDEX_GEOCODER_ENABLED=false
docker-compose restart app
```

Или установите в `application.yaml`:
```yaml
yandex:
  geocoder:
    enabled: false
```

## Troubleshooting

### Ошибка "API key not configured"
- Проверьте, что переменная `YANDEX_GEOCODER_API_KEY` установлена
- Проверьте, что `YANDEX_GEOCODER_ENABLED=true`

### Ошибка "Invalid API key"
- Проверьте правильность ключа
- Убедитесь, что ключ активен в Yandex Cloud Console

### Нет результатов от Yandex
- Проверьте лимиты API
- Проверьте формат адреса (должен быть на русском языке)
- Проверьте логи на наличие ошибок

