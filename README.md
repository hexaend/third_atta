# Город и погода

Приложение для Android на Kotlin и Jetpack Compose. По умолчанию показывает погоду в Воронеже. Для другого города достаточно ввести его название на русском или английском языке.

## Как работает

- [Retrofit](app/src/main/java/Weather.kt) запрашивает у Open-Meteo координаты первого найденного города, затем текущую температуру, влажность и скорость ветра.
- [Firebase Authentication](app/src/main/java/MainActivity.kt) отвечает за регистрацию и вход по почте и паролю. После перезапуска вход сохраняется.
- [AppMetrica](app/src/main/java/Weather.kt) получает событие `city_search` с параметрами `city` и `country` после успешного поиска. Автоматическая загрузка при запуске в статистику поиска не попадает.

## Запуск

Откройте проект в Android Studio и запустите на устройстве или эмуляторе с Android 8.0 или новее. Для сборки нужен Android SDK 37. Без настроек сервисов погода доступна в гостевом режиме.

Для подключения Firebase зарегистрируйте Android-приложение `ru.hexaend` и включите Email/Password в разделе Authentication. В корневом файле `local.properties` укажите настройки из `google-services.json` и ключ приложения из AppMetrica.

| Переменная | Значение |
| --- | --- |
| `FIREBASE_APP_ID` | `client_info.mobilesdk_app_id` |
| `FIREBASE_API_KEY` | `api_key[].current_key` |
| `FIREBASE_PROJECT_ID` | `project_info.project_id` |
| `APP_METRICA_KEY` | API key для SDK AppMetrica |
