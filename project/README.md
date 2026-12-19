# NextLesson для Android

Исходники приложения и виджета для Android 8 и новее. Для сборки нужны JDK 17, Android SDK 35 и Gradle 8.9. Сборка в GitHub Actions загружает языковые модели для распознавания скриншотов и проверяет подпись APK перед публикацией.

Для локальной сборки выполни из каталога `project` команду `gradle assembleDebug`. Для распознавания текста положи файлы `ukr.traineddata`, `rus.traineddata` и `eng.traineddata` из [tessdata_fast 4.1.0](https://github.com/tesseract-ocr/tessdata_fast/tree/4.1.0) в `app/src/main/assets/tessdata/` перед сборкой. Локальный ключ подписи может отличаться от ключа опубликованного APK.
