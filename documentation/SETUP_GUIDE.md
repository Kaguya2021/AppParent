# PARENT GUARD — Полная инструкция по установке и запуску

> Важно: проект использует облачную базу данных Neon, сервер Render и системные разрешения Android, поэтому требуется первоначальная настройка сервисов (ПК и Android Studio **не обязательны** — сборка APK выполняется на GitHub Actions).

## 1. Создание базы данных Neon PostgreSQL
1. Зарегистрируйтесь на `https://neon.tech` и создайте новый проект (например, `parent-guard`).
2. Скопируйте строку подключения **Connection String** (выглядит как `postgresql://USER:PASSWORD@ep-xxxx.aws.neon.tech/neondb?sslmode=require`).
3. Откройте вкладку **SQL Editor** в панели Neon.
4. Вставьте всё содержимое файла `database/migrations/001_init.sql` и нажмите **Run**.

## 2. Развёртывание Backend на Render.com
1. Зайдите на `https://render.com` → **New +** → **Web Service**.
2. Подключите ваш GitHub-репозиторий `AppParent`.
3. Укажите настройки:
   - **Root Directory:** `backend`
   - **Build Command:** `npm install`
   - **Start Command:** `npm start`
4. В разделе **Environment Variables** добавьте:
   - `DATABASE_URL` = ваша строка подключения Neon.
   - `JWT_SECRET` = случайная строка длиной от 32 символов.
   - `CORS_ORIGIN` = `*`
   - `FIREBASE_SERVICE_ACCOUNT_JSON` = (опционально) JSON-ключ сервисного аккаунта Firebase для push-уведомлений.
5. Нажмите **Create Web Service**. После деплоя проверьте `https://ВАШ-АДРЕС.onrender.com/health` — должен вернуться `{ "status": "ok" }`.

## 3. Указание адреса сервера для Android-приложений
Перед сборкой APK замените `parent-guard-api.onrender.com` на ваш реальный домен Render в файлах:
- `android/parent/build.gradle.kts` (`API_BASE_URL` и `WS_BASE_URL`)
- `android/child/build.gradle.kts` (`API_BASE_URL` и `WS_BASE_URL`)
- `frontend/shared/src/main/java/com/parentguard/shared/network/SessionManager.kt` (`DEFAULT_BASE_URL`)

## 4. Сборка APK без ПК (через GitHub Actions)
1. Убедитесь, что в корне репозитория на GitHub есть файл `.github/workflows/build-apk.yml`.
2. Перейдите во вкладку **Actions** в репозитории на GitHub.
3. Откройте последний запуск **Build PARENT and SAPER APKs** (или нажмите **Run workflow**).
4. После завершения (~3–5 минут) скачайте в блоке **Artifacts**:
   - `PARENT-apk` (`parent-debug.apk` — для телефона родителя)
   - `SAPER-apk` (`child-debug.apk` — для телефона ребёнка)

*(Если используете ПК и Android Studio: откройте папку `parent-guard/android`, дождитесь Gradle Sync и выполните `Build -> Build APK(s)`.)*

## 5. Подключение двух устройств
1. Установите **PARENT** на смартфон родителя, создайте аккаунт (`PARENT`), создайте семейную группу и нажмите **Сгенерировать новый код** (6 цифр).
2. Установите **SAPER** на смартфон ребёнка, прочитайте список передаваемых данных, введите 6-значный код и подтвердите подключение.
3. В **SAPER** откройте вкладку **Разрешения** и по шагам выдайте:
   - Геолокацию и геолокацию в фоне (для карты и безопасных зон).
   - Уведомления (для прозрачного статуса фоновой службы).
   - Usage Access в системных настройках Android (для статистики экранного времени).
4. Чтобы остановить передачу в любой момент, ребёнок может отключить разрешения в настройках Android или нажать **Отключить устройство и отозвать доступ** в кабинете **SAPER**.
