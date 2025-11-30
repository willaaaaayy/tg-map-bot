#!/bin/bash
# Скрипт для настройки Telegram webhook через ngrok

# Проверяем, что приложение запущено
if ! curl -s http://localhost:8080/webhook/health > /dev/null; then
    echo "❌ Приложение не запущено на localhost:8080"
    echo "Запустите: docker-compose up -d"
    exit 1
fi

# Проверяем наличие токена (аргумент или переменная окружения)
if [ -n "$1" ]; then
    export TELEGRAM_BOT_TOKEN="$1"
elif [ -z "$TELEGRAM_BOT_TOKEN" ]; then
    echo "❌ TELEGRAM_BOT_TOKEN не установлен"
    echo ""
    echo "Использование:"
    echo "  ./setup-webhook.sh <your_bot_token>"
    echo "  или"
    echo "  export TELEGRAM_BOT_TOKEN=your_token"
    echo "  ./setup-webhook.sh"
    exit 1
fi

# Проверяем, установлен ли ngrok
if ! command -v ngrok &> /dev/null; then
    echo "❌ Ngrok не установлен"
    echo ""
    echo "Установите: brew install ngrok/ngrok/ngrok"
    exit 1
fi

# Проверяем, настроен ли ngrok (опционально, но рекомендуется)
if ! ngrok config check &> /dev/null; then
    echo "⚠️  Ngrok не настроен (это нормально для первого запуска)"
    echo "   Для стабильной работы рекомендуется зарегистрироваться на https://ngrok.com"
    echo "   и выполнить: ngrok config add-authtoken <your_token>"
    echo ""
fi

# Проверяем, не запущен ли уже ngrok
if curl -s http://localhost:4040/api/tunnels > /dev/null 2>&1; then
    echo "⚠️  Ngrok уже запущен, используем существующий туннель"
    NGROK_PID=""
else
    echo "🚀 Запускаем ngrok..."
    echo ""
    
    # Запускаем ngrok в фоне
    ngrok http 8080 > /tmp/ngrok.log 2>&1 &
    NGROK_PID=$!
    
    # Ждём запуска ngrok (проверяем готовность API)
    echo "⏳ Ожидаем запуска ngrok..."
    for i in {1..10}; do
        sleep 1
        if curl -s http://localhost:4040/api/tunnels > /dev/null 2>&1; then
            echo "✅ Ngrok запущен"
            break
        fi
        if [ $i -eq 10 ]; then
            echo "❌ Ngrok не запустился за 10 секунд"
            echo "Проверьте логи: tail -f /tmp/ngrok.log"
            kill $NGROK_PID 2>/dev/null
            exit 1
        fi
    done
fi

# Получаем публичный URL (пробуем несколько раз, так как туннель может создаваться)
NGROK_URL=""
for i in {1..5}; do
    sleep 1
    NGROK_URL=$(curl -s http://localhost:4040/api/tunnels 2>/dev/null | python3 -c "
import sys, json
try:
    data = json.load(sys.stdin)
    if 'tunnels' in data and len(data['tunnels']) > 0:
        for tunnel in data['tunnels']:
            if tunnel.get('proto') == 'https':
                print(tunnel['public_url'])
                break
except Exception as e:
    pass
" 2>/dev/null)
    if [ -n "$NGROK_URL" ]; then
        break
    fi
done

if [ -z "$NGROK_URL" ]; then
    echo "❌ Не удалось получить URL от ngrok"
    echo ""
    echo "Возможные причины:"
    echo "  1. Ngrok требует регистрации (бесплатно на https://ngrok.com)"
    echo "  2. Ngrok не запустился корректно"
    echo ""
    echo "Попробуйте:"
    echo "  1. Зарегистрируйтесь на https://ngrok.com"
    echo "  2. Выполните: ngrok config add-authtoken <your_token>"
    echo "  3. Или запустите ngrok вручную: ngrok http 8080"
    if [ -n "$NGROK_PID" ]; then
        kill $NGROK_PID 2>/dev/null
    fi
    exit 1
fi

WEBHOOK_URL="${NGROK_URL}/webhook/telegram"
echo "✅ Ngrok URL: $NGROK_URL"
echo "📡 Webhook URL: $WEBHOOK_URL"
echo ""

# Проверяем токен перед настройкой webhook
echo "🔍 Проверяем токен бота..."
CHECK_RESPONSE=$(curl -s "https://api.telegram.org/bot${TELEGRAM_BOT_TOKEN}/getMe")
if ! echo "$CHECK_RESPONSE" | grep -q '"ok":true'; then
    echo "❌ Токен бота невалиден!"
    echo ""
    echo "Ответ от API:"
    echo "$CHECK_RESPONSE" | head -5
    echo ""
    echo "Проверьте токен:"
    echo "  1. Убедитесь, что скопировали токен полностью"
    echo "  2. Проверьте токен у @BotFather командой /token"
    echo "  3. Используйте скрипт: ./test-webhook-token.sh <your_token>"
    if [ -n "$NGROK_PID" ]; then
        kill $NGROK_PID 2>/dev/null
    fi
    exit 1
fi
echo "✅ Токен валиден"

# Устанавливаем webhook
echo "🔧 Настраиваем Telegram webhook..."
RESPONSE=$(curl -s -X POST "https://api.telegram.org/bot${TELEGRAM_BOT_TOKEN}/setWebhook?url=${WEBHOOK_URL}")

if echo "$RESPONSE" | grep -q '"ok":true'; then
    echo "✅ Webhook успешно настроен!"
    echo ""
    echo "Теперь отправьте сообщение боту в Telegram"
    echo "Для остановки ngrok нажмите Ctrl+C или выполните: kill $NGROK_PID"
else
    echo "❌ Ошибка настройки webhook:"
    echo "$RESPONSE"
    kill $NGROK_PID 2>/dev/null
    exit 1
fi

# Ждём сигнала для остановки
if [ -n "$NGROK_PID" ]; then
    trap "kill $NGROK_PID 2>/dev/null; exit" INT TERM
    wait $NGROK_PID
else
    echo ""
    echo "ℹ️  Ngrok работает в другом процессе"
    echo "Для остановки найдите процесс: ps aux | grep ngrok"
fi

