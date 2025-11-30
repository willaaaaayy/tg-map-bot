#!/bin/bash
# Скрипт для проверки токена бота

if [ -z "$1" ]; then
    echo "❌ Укажите токен бота"
    echo "Использование: ./test-webhook-token.sh <your_bot_token>"
    exit 1
fi

TOKEN="$1"

echo "🔍 Проверяем токен бота..."
echo ""

# Проверяем информацию о боте
RESPONSE=$(curl -s "https://api.telegram.org/bot${TOKEN}/getMe")

if echo "$RESPONSE" | grep -q '"ok":true'; then
    echo "✅ Токен валиден!"
    echo ""
    echo "Информация о боте:"
    echo "$RESPONSE" | python3 -c "
import sys, json
try:
    data = json.load(sys.stdin)
    if data.get('ok'):
        bot = data.get('result', {})
        print(f\"  Имя: {bot.get('first_name', 'N/A')}\")
        print(f\"  Username: @{bot.get('username', 'N/A')}\")
        print(f\"  ID: {bot.get('id', 'N/A')}\")
except:
    print('  (не удалось распарсить)')
" 2>/dev/null || echo "$RESPONSE"
else
    echo "❌ Токен невалиден или бот не найден"
    echo ""
    echo "Ответ от API:"
    echo "$RESPONSE"
    echo ""
    echo "Возможные причины:"
    echo "  1. Токен указан неверно"
    echo "  2. Бот был удален"
    echo "  3. Токен был отозван"
    echo ""
    echo "Проверьте токен у @BotFather командой /token"
    exit 1
fi

