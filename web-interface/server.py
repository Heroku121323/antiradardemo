#!/usr/bin/env python3
"""
Android Emulator Remote Control Server
Сервер для удаленного управления Android эмулятором
"""

import os
import sys
import json
import time
import subprocess
import threading
import signal
from pathlib import Path
from flask import Flask, request, jsonify, send_file, render_template
from werkzeug.utils import secure_filename
import psutil

app = Flask(__name__)

# Конфигурация
CONFIG = {
    'ANDROID_SDK_ROOT': os.environ.get('ANDROID_SDK_ROOT', '/opt/android-sdk'),
    'EMULATOR_NAME': 'remote_emulator',
    'AVD_NAME': 'Pixel_4_API_33',
    'UPLOAD_FOLDER': '/tmp/apk_uploads',
    'EMULATOR_PORT': 5554,
    'ADB_PORT': 5555,
    'MAX_FILE_SIZE': 100 * 1024 * 1024,  # 100MB
}

# Глобальные переменные состояния
emulator_process = None
emulator_start_time = None
app_package = 'com.speedcamera.alert'

class EmulatorManager:
    def __init__(self):
        self.process = None
        self.start_time = None
        self.is_running = False
        
    def start(self):
        """Запуск эмулятора"""
        try:
            if self.is_running:
                return {'success': False, 'error': 'Эмулятор уже запущен'}
            
            # Проверяем наличие Android SDK
            if not os.path.exists(CONFIG['ANDROID_SDK_ROOT']):
                return {'success': False, 'error': 'Android SDK не найден'}
            
            # Пути к инструментам
            emulator_path = os.path.join(CONFIG['ANDROID_SDK_ROOT'], 'emulator', 'emulator')
            adb_path = os.path.join(CONFIG['ANDROID_SDK_ROOT'], 'platform-tools', 'adb')
            
            if not os.path.exists(emulator_path):
                return {'success': False, 'error': 'Emulator не найден в Android SDK'}
            
            # Команда запуска эмулятора
            cmd = [
                emulator_path,
                '-avd', CONFIG['AVD_NAME'],
                '-port', str(CONFIG['EMULATOR_PORT']),
                '-no-audio',
                '-no-window',
                '-gpu', 'swiftshader_indirect',
                '-camera-back', 'webcam0',
                '-camera-front', 'webcam0',
                '-qemu', '-enable-kvm'
            ]
            
            # Запускаем эмулятор в фоновом режиме
            self.process = subprocess.Popen(
                cmd,
                stdout=subprocess.PIPE,
                stderr=subprocess.PIPE,
                preexec_fn=os.setsid
            )
            
            self.start_time = time.time()
            self.is_running = True
            
            # Ждем запуска эмулятора
            self._wait_for_emulator()
            
            return {'success': True, 'message': 'Эмулятор запущен'}
            
        except Exception as e:
            return {'success': False, 'error': str(e)}
    
    def stop(self):
        """Остановка эмулятора"""
        try:
            if not self.is_running or not self.process:
                return {'success': False, 'error': 'Эмулятор не запущен'}
            
            # Завершаем процесс эмулятора
            os.killpg(os.getpgid(self.process.pid), signal.SIGTERM)
            
            # Ждем завершения
            try:
                self.process.wait(timeout=10)
            except subprocess.TimeoutExpired:
                os.killpg(os.getpgid(self.process.pid), signal.SIGKILL)
            
            self.process = None
            self.start_time = None
            self.is_running = False
            
            return {'success': True, 'message': 'Эмулятор остановлен'}
            
        except Exception as e:
            return {'success': False, 'error': str(e)}
    
    def _wait_for_emulator(self, timeout=120):
        """Ожидание готовности эмулятора"""
        adb_path = os.path.join(CONFIG['ANDROID_SDK_ROOT'], 'platform-tools', 'adb')
        
        start_time = time.time()
        while time.time() - start_time < timeout:
            try:
                # Проверяем подключение через adb
                result = subprocess.run(
                    [adb_path, 'devices'],
                    capture_output=True,
                    text=True,
                    timeout=5
                )
                
                if f'emulator-{CONFIG["EMULATOR_PORT"]}' in result.stdout:
                    return True
                    
            except subprocess.TimeoutExpired:
                pass
            
            time.sleep(2)
        
        return False
    
    def get_status(self):
        """Получение статуса эмулятора"""
        if not self.is_running or not self.process:
            return {
                'running': False,
                'uptime': 0,
                'pid': None
            }
        
        uptime = time.time() - self.start_time if self.start_time else 0
        
        return {
            'running': True,
            'uptime': int(uptime),
            'pid': self.process.pid
        }

# Создаем менеджер эмулятора
emulator_manager = EmulatorManager()

@app.route('/')
def index():
    """Главная страница"""
    return send_file('index.html')

@app.route('/api/emulator/start', methods=['POST'])
def start_emulator():
    """API для запуска эмулятора"""
    result = emulator_manager.start()
    return jsonify(result)

@app.route('/api/emulator/stop', methods=['POST'])
def stop_emulator():
    """API для остановки эмулятора"""
    result = emulator_manager.stop()
    return jsonify(result)

@app.route('/api/emulator/status', methods=['GET'])
def get_emulator_status():
    """API для получения статуса эмулятора"""
    status = emulator_manager.get_status()
    return jsonify(status)

@app.route('/api/app/install', methods=['POST'])
def install_app():
    """API для установки приложения"""
    try:
        if not emulator_manager.is_running:
            return jsonify({'success': False, 'error': 'Эмулятор не запущен'})
        
        # Ищем APK файл
        apk_files = list(Path(CONFIG['UPLOAD_FOLDER']).glob('*.apk'))
        if not apk_files:
            return jsonify({'success': False, 'error': 'APK файл не найден'})
        
        # Берем последний загруженный APK
        apk_path = max(apk_files, key=os.path.getctime)
        
        # Устанавливаем через adb
        adb_path = os.path.join(CONFIG['ANDROID_SDK_ROOT'], 'platform-tools', 'adb')
        result = subprocess.run(
            [adb_path, '-s', f'emulator-{CONFIG["EMULATOR_PORT"]}', 'install', str(apk_path)],
            capture_output=True,
            text=True,
            timeout=60
        )
        
        if result.returncode == 0:
            return jsonify({'success': True, 'message': 'Приложение установлено'})
        else:
            return jsonify({'success': False, 'error': result.stderr})
            
    except Exception as e:
        return jsonify({'success': False, 'error': str(e)})

@app.route('/api/app/launch', methods=['POST'])
def launch_app():
    """API для запуска приложения"""
    try:
        if not emulator_manager.is_running:
            return jsonify({'success': False, 'error': 'Эмулятор не запущен'})
        
        adb_path = os.path.join(CONFIG['ANDROID_SDK_ROOT'], 'platform-tools', 'adb')
        
        # Запускаем приложение
        result = subprocess.run(
            [adb_path, '-s', f'emulator-{CONFIG["EMULATOR_PORT"]}', 
             'shell', 'am', 'start', '-n', f'{app_package}/.MainActivity'],
            capture_output=True,
            text=True,
            timeout=10
        )
        
        if result.returncode == 0:
            return jsonify({'success': True, 'message': 'Приложение запущено'})
        else:
            return jsonify({'success': False, 'error': result.stderr})
            
    except Exception as e:
        return jsonify({'success': False, 'error': str(e)})

@app.route('/api/app/uninstall', methods=['POST'])
def uninstall_app():
    """API для удаления приложения"""
    try:
        if not emulator_manager.is_running:
            return jsonify({'success': False, 'error': 'Эмулятор не запущен'})
        
        adb_path = os.path.join(CONFIG['ANDROID_SDK_ROOT'], 'platform-tools', 'adb')
        
        # Удаляем приложение
        result = subprocess.run(
            [adb_path, '-s', f'emulator-{CONFIG["EMULATOR_PORT"]}', 
             'uninstall', app_package],
            capture_output=True,
            text=True,
            timeout=30
        )
        
        if result.returncode == 0:
            return jsonify({'success': True, 'message': 'Приложение удалено'})
        else:
            return jsonify({'success': False, 'error': result.stderr})
            
    except Exception as e:
        return jsonify({'success': False, 'error': str(e)})

@app.route('/api/app/upload', methods=['POST'])
def upload_apk():
    """API для загрузки APK файла"""
    try:
        if 'apk' not in request.files:
            return jsonify({'success': False, 'error': 'Файл не найден'})
        
        file = request.files['apk']
        if file.filename == '':
            return jsonify({'success': False, 'error': 'Файл не выбран'})
        
        if not file.filename.endswith('.apk'):
            return jsonify({'success': False, 'error': 'Файл должен быть APK'})
        
        # Создаем папку для загрузок
        os.makedirs(CONFIG['UPLOAD_FOLDER'], exist_ok=True)
        
        # Сохраняем файл
        filename = secure_filename(file.filename)
        file_path = os.path.join(CONFIG['UPLOAD_FOLDER'], filename)
        file.save(file_path)
        
        return jsonify({'success': True, 'message': 'Файл загружен'})
        
    except Exception as e:
        return jsonify({'success': False, 'error': str(e)})

@app.route('/emulator/screen')
def emulator_screen():
    """Страница с экраном эмулятора"""
    return """
    <!DOCTYPE html>
    <html>
    <head>
        <title>Android Emulator Screen</title>
        <style>
            body { margin: 0; padding: 0; background: #000; }
            #screen { width: 100%; height: 100vh; border: none; }
        </style>
    </head>
    <body>
        <iframe id="screen" src="http://localhost:6080/vnc.html?autoconnect=true&resize=scale&quality=6" 
                allowfullscreen></iframe>
    </body>
    </html>
    """

@app.route('/api/screenshot', methods=['POST'])
def take_screenshot():
    """API для создания скриншота"""
    try:
        if not emulator_manager.is_running:
            return jsonify({'success': False, 'error': 'Эмулятор не запущен'})
        
        adb_path = os.path.join(CONFIG['ANDROID_SDK_ROOT'], 'platform-tools', 'adb')
        screenshot_path = '/tmp/screenshot.png'
        
        # Создаем скриншот
        result = subprocess.run(
            [adb_path, '-s', f'emulator-{CONFIG["EMULATOR_PORT"]}', 
             'exec-out', 'screencap', '-p'],
            capture_output=True,
            timeout=10
        )
        
        if result.returncode == 0:
            with open(screenshot_path, 'wb') as f:
                f.write(result.stdout)
            return jsonify({'success': True, 'screenshot': screenshot_path})
        else:
            return jsonify({'success': False, 'error': 'Ошибка создания скриншота'})
            
    except Exception as e:
        return jsonify({'success': False, 'error': str(e)})

def cleanup():
    """Очистка при завершении"""
    if emulator_manager.is_running:
        emulator_manager.stop()

def signal_handler(signum, frame):
    """Обработчик сигналов"""
    cleanup()
    sys.exit(0)

if __name__ == '__main__':
    # Создаем необходимые папки
    os.makedirs(CONFIG['UPLOAD_FOLDER'], exist_ok=True)
    
    # Регистрируем обработчики сигналов
    signal.signal(signal.SIGINT, signal_handler)
    signal.signal(signal.SIGTERM, signal_handler)
    
    print("🚀 Запуск Android Emulator Remote Control Server")
    print(f"📱 Android SDK: {CONFIG['ANDROID_SDK_ROOT']}")
    print(f"🎮 AVD: {CONFIG['AVD_NAME']}")
    print(f"🌐 Веб-интерфейс: http://localhost:5000")
    
    try:
        app.run(host='0.0.0.0', port=5000, debug=False)
    finally:
        cleanup()
