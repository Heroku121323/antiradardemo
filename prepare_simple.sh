#!/bin/bash

# Упрощенный скрипт для подготовки APK к загрузке на Appetize.io
echo "🚀 Подготовка APK для Appetize.io (упрощенная версия)"
echo "====================================================="

# Создаем папку для готовых APK
mkdir -p ./ready_for_upload

# 1. Копируем debug APK (он уже готов к использованию)
DEBUG_APK="./app/build/outputs/apk/debug/app-debug.apk"
if [ -f "$DEBUG_APK" ]; then
    cp "$DEBUG_APK" "./ready_for_upload/speedcamera-appetize.apk"
    echo "✅ Debug APK скопирован как speedcamera-appetize.apk"
else
    echo "❌ Debug APK не найден"
    exit 1
fi

# 2. Копируем release APK (без подписи, но Appetize.io может его принять)
RELEASE_APK="./app/build/outputs/apk/release/app-release-unsigned.apk"
if [ -f "$RELEASE_APK" ]; then
    cp "$RELEASE_APK" "./ready_for_upload/speedcamera-release.apk"
    echo "✅ Release APK скопирован как speedcamera-release.apk"
fi

# 3. Создаем информацию о приложении
echo "📋 Создание информации о приложении..."
cat > "./ready_for_upload/app_info.txt" << EOF
Speed Camera Alert - Android App
================================

Версия: 1.0
Package: com.speedcamera.alert
Дата сборки: $(date)

Файлы:
- speedcamera-appetize.apk (debug версия, рекомендуется для Appetize.io)
- speedcamera-release.apk (release версия, без подписи)

Размеры:
- Debug APK: $(du -h "$DEBUG_APK" | cut -f1)
- Release APK: $(du -h "$RELEASE_APK" | cut -f1)

Описание:
Android приложение для предупреждения о камерах контроля скорости в России.

Функции:
- 📍 Показ карты с камерами контроля скорости
- 🚗 Определение текущей скорости по GPS
- ⚠️ Предупреждения о приближении к камере
- 🔔 Push-уведомления
- 🔄 Фоновая работа

Технологии:
- Kotlin + Java
- Google Maps SDK
- Room Database
- Retrofit + OkHttp
- Hilt DI
- WorkManager

Инструкция для Appetize.io:
===========================

1. Перейдите на https://appetize.io/upload
2. Загрузите файл: speedcamera-appetize.apk
3. Выберите устройство: Pixel 4 или новее
4. API Level: 24+ (Android 7.0+)
5. Включите GPS и разрешения для тестирования

Важные настройки для тестирования:
- Включите Location Services
- Разрешите доступ к местоположению
- Включите уведомления
- Для полного тестирования нужен реальный GPS сигнал

Примечания:
- Приложение использует Google Maps API
- Требует интернет-соединение для загрузки данных камер
- GPS необходим для определения скорости и местоположения

EOF

# 4. Показываем информацию о готовых файлах
echo ""
echo "🎉 Подготовка завершена!"
echo "========================="
echo "📁 Готовые файлы в папке: ./ready_for_upload/"
echo ""
ls -lh ./ready_for_upload/
echo ""
echo "📱 Для загрузки на Appetize.io используйте:"
echo "   - speedcamera-appetize.apk (рекомендуется)"
echo ""
echo "🌐 Перейдите на https://appetize.io/upload"
echo "   и загрузите APK файл"
echo ""
echo "📋 Дополнительная информация в файле app_info.txt"
