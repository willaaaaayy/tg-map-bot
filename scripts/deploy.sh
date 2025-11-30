#!/bin/bash
# Скрипт для деплоя на VPS

set -e

echo "🚀 Starting deployment..."

# Создаем backup перед обновлением
if [ -f "./scripts/backup.sh" ]; then
    echo "📦 Creating backup..."
    ./scripts/backup.sh
fi

# Обновляем код
echo "📥 Pulling latest changes..."
git pull origin main || git pull origin master

# Пересобираем образ
echo "🔨 Building Docker image..."
docker-compose -f docker-compose.prod.yml build

# Останавливаем старые контейнеры
echo "🛑 Stopping old containers..."
docker-compose -f docker-compose.prod.yml down

# Запускаем новые контейнеры
echo "▶️  Starting new containers..."
docker-compose -f docker-compose.prod.yml up -d

# Ждем запуска приложения
echo "⏳ Waiting for application to start..."
sleep 10

# Проверяем здоровье приложения
echo "🏥 Checking application health..."
if curl -f http://localhost:8080/webhook/health > /dev/null 2>&1; then
    echo "✅ Application is healthy!"
else
    echo "⚠️  Application health check failed, but continuing..."
fi

# Показываем статус
echo "📊 Container status:"
docker-compose -f docker-compose.prod.yml ps

echo "✅ Deployment completed!"

