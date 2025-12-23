#!/bin/bash

# Скрипт для подготовки APK к загрузке на Appetize.io
# Автор: AI Assistant
# Дата: $(date)

echo "🚀 Подготовка APK для Appetize.io"
echo "=================================="

# Создаем папку для готовых APK
mkdir -p ./ready_for_upload

# 1. Создаем keystore для подписи (если не существует)
KEYSTORE_PATH="./app/speedcamera.keystore"
KEYSTORE_PASSWORD="speedcamera123"
KEY_ALIAS="speedcamera"
KEY_PASSWORD="speedcamera123"

if [ ! -f "$KEYSTORE_PATH" ]; then
    echo "📝 Создание keystore для подписи APK..."
    keytool -genkey -v -keystore "$KEYSTORE_PATH" -alias "$KEY_ALIAS" \
        -keyalg RSA -keysize 2048 -validity 10000 \
        -storepass "$KEYSTORE_PASSWORD" -keypass "$KEY_PASSWORD" \
        -dname "CN=SpeedCamera, OU=Development, O=SpeedCamera, L=Moscow, S=Moscow, C=RU"
    
    if [ $? -eq 0 ]; then
        echo "✅ Keystore создан успешно"
    else
        echo "❌ Ошибка создания keystore"
        exit 1
    fi
else
    echo "✅ Keystore уже существует"
fi

# 2. Подписываем APK
echo "🔐 Подписание APK..."
UNSIGNED_APK="./app/build/outputs/apk/release/app-release-unsigned.apk"
SIGNED_APK="./ready_for_upload/speedcamera-signed.apk"

if [ -f "$UNSIGNED_APK" ]; then
    # Выравниваем APK
    zipalign -v 4 "$UNSIGNED_APK" "$SIGNED_APK"
    
    if [ $? -eq 0 ]; then
        echo "✅ APK выровнен успешно"
    else
        echo "❌ Ошибка выравнивания APK"
        exit 1
    fi
    
    # Подписываем APK
    apksigner sign --ks "$KEYSTORE_PATH" --ks-key-alias "$KEY_ALIAS" \
        --ks-pass pass:"$KEYSTORE_PASSWORD" --key-pass pass:"$KEY_PASSWORD" \
        --out "$SIGNED_APK" "$SIGNED_APK"
    
    if [ $? -eq 0 ]; then
        echo "✅ APK подписан успешно"
    else
        echo "❌ Ошибка подписи APK"
        exit 1
    fi
else
    echo "❌ Не найден unsigned APK файл"
    exit 1
fi

# 3. Проверяем подпись
echo "🔍 Проверка подписи APK..."
apksigner verify "$SIGNED_APK"

if [ $? -eq 0 ]; then
    echo "✅ Подпись APK корректна"
else
    echo "❌ Ошибка проверки подписи"
    exit 1
fi

# 4. Создаем копию debug APK (на случай если нужен)
DEBUG_APK="./app/build/outputs/apk/debug/app-debug.apk"
if [ -f "$DEBUG_APK" ]; then
    cp "$DEBUG_APK" "./ready_for_upload/speedcamera-debug.apk"
    echo "✅ Debug APK скопирован"
fi

# 5. Создаем информацию о приложении
echo "📋 Создание информации о приложении..."
cat > "./ready_for_upload/app_info.txt" << EOF
Speed Camera Alert - Android App
================================

Версия: 1.0
Package: com.speedcamera.alert
Размер: $(du -h "$SIGNED_APK" | cut -f1)
Дата сборки: $(date)

Файлы:
- speedcamera-signed.apk (релизная версия, подписанная)
- speedcamera-debug.apk (отладочная версия)

Описание:
Android приложение для предупреждения о камерах контроля скорости в России.

Функции:
- Показ карты с камерами контроля скорости
- Определение текущей скорости по GPS
- Предупреждения о приближении к камере
- Push-уведомления
- Фоновая работа

Технологии:
- Kotlin + Java
- Google Maps SDK
- Room Database
- Retrofit + OkHttp
- Hilt DI
- WorkManager

Для Appetize.io:
1. Загрузите speedcamera-signed.apk
2. Выберите Android устройство (рекомендуется Pixel 4 или новее)
3. API Level: 24+ (Android 7.0+)
4. Включите GPS и разрешения для тестирования

EOF

# 6. Показываем информацию о готовых файлах
echo ""
echo "🎉 Подготовка завершена!"
echo "========================="
echo "📁 Готовые файлы в папке: ./ready_for_upload/"
echo ""
ls -lh ./ready_for_upload/
echo ""
echo "📱 Для загрузки на Appetize.io используйте:"
echo "   - speedcamera-signed.apk (рекомендуется)"
echo "   - speedcamera-debug.apk (альтернатива)"
echo ""
echo "🌐 Перейдите на https://appetize.io/upload"
echo "   и загрузите один из APK файлов"
echo ""
echo "📋 Дополнительная информация в файле app_info.txt"
