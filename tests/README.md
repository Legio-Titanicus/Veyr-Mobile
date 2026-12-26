# Проверки Veyr Android

Для сборки нужны JDK, Android SDK 36, Build Tools 36.1.0, curl, zip, unzip и Python 3.9+. Команда `./build-native.sh` проверяет контрольные суммы зависимостей и строит список ссылок на библиотеки Python для четырёх архитектур.

Из корня проекта можно выполнить локальные проверки.

```sh
./tests/run-palette.sh
./tests/run-buffer.sh
mkdir -p build-native/error-tests
javac -d build-native/error-tests app/src/main/java/tessych/veyr/mobile/OnlineError.java app/src/main/java/tessych/veyr/mobile/I18n.java tests/OnlineErrorTest.java
java -cp build-native/error-tests tessych.veyr.mobile.OnlineErrorTest
```

После сборки `python3 tests/run-online.py` проверяет библиотеки в APK и запускает поиск и получение метаданных обоих сервисов на компьютере.

## Проверка установленного APK

Для тестового эмулятора укажи его серийный номер из `adb devices`. Для проверки обновления сначала выполни хотя бы один поиск в версии 0.3.0, подписанной тем же ключом. Установка с флагом `-r` сохраняет данные.

```sh
export ANDROID_SERIAL=emulator-5580
adb install --no-incremental -r build-native/Veyr-Android-debug.apk
./tests/run-android-online.sh
```

Тест устанавливает вспомогательный APK, перезапускает процесс Veyr в режиме инструментирования, проверяет zlib и yt-dlp, затем ищет треки и получает адрес первого потока каждого сервиса. Запросы идут в YouTube и SoundCloud. Аудио не скачивается. Адреса потоков не выводятся.

## Задержка запуска

Для подключения к локальному тестовому HTTP-серверу в `run-buffer.sh` нужен только JDK. Проверяются последовательное чтение, перемотка в обе стороны, переход через границу кольцевого буфера, конец файла, ошибочные ответы HTTP и отмена.

После выбора трека на Android проверь `adb logcat -s VeyrTiming:I`. Каждая отметка показывает суммарное время с момента выбора в миллисекундах. Разность между `prepared` и `stream URL ready` показывает задержку подготовки потока после получения ссылки. `range headers ready` означает, что сервер подтвердил диапазон байтов. `platform streaming` означает, что запрос передан штатному HTTP-плееру. Готовность декодера не учитывает задержку аудиоустройства.
