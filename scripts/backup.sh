#!/bin/bash
# Скрипт для создания backup базы данных

BACKUP_DIR="${BACKUP_DIR:-./backups}"
DATE=$(date +%Y%m%d_%H%M%S)
BACKUP_FILE="$BACKUP_DIR/backup_$DATE.sql"

# Создаем директорию для backup, если её нет
mkdir -p "$BACKUP_DIR"

# Создаем backup
echo "Creating backup..."
docker-compose exec -T db pg_dump -U postgres tg_bot > "$BACKUP_FILE"

if [ $? -eq 0 ]; then
    # Сжимаем backup
    echo "Compressing backup..."
    gzip "$BACKUP_FILE"
    
    # Удаляем старые backup (старше 7 дней)
    echo "Cleaning old backups..."
    find "$BACKUP_DIR" -name "backup_*.sql.gz" -mtime +7 -delete
    
    echo "✅ Backup created: $BACKUP_FILE.gz"
else
    echo "❌ Backup failed!"
    exit 1
fi

