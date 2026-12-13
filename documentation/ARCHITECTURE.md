# PARENT GUARD — Архитектура системы (Этап 1)

## 1. Общая схема
- **PARENT (`android/parent`)**: Android-приложение родителя (Kotlin + Jetpack Compose + MapLibre/OSM + FCM + WebSocket).
- **SAPER (`android/child`)**: Android-приложение-компаньон ребёнка (Kotlin + Jetpack Compose + FusedLocationProviderClient + UsageStatsManager + FCM + прозрачный кабинет).
- **Shared UI (`frontend/shared`)**: Единая дизайн-система Dark Navy (`#070D1D`, акценты `#3B82F6` и `#06B6D4`), общие модели данных и локализация (`ru` по умолчанию, `ky` — кыргызский).
- **Backend (`backend/`)**: Node.js + Express + WebSocket (ws) + JWT + bcrypt + Zod + Helmet + Rate Limit, хостинг на Render.com.
- **Database (`database/`)**: Neon PostgreSQL (миграции SQL для пользователей, семейных групп, одноразовых кодов привязки, координат GPS, безопасных зон, статистики приложений и журнала событий).

## 2. План поэтапной реализации
- **Этап 1**: Архитектура и структура папок (выполнено).
- **Этап 2**: UI/UX обоих Android-приложений — экраны PARENT и SAPER, Dark Navy, RU/KY (выполнено).
- **Этап 3–4**: Backend (Node.js + Express + WebSocket) и Neon PostgreSQL (SQL-миграции, `.env.example`, `package.json`).
- **Этап 5**: Авторизация (JWT, bcrypt) и семейная привязка через одноразовый 6-значный код + отзыв доступа.
- **Этап 6**: Live Location (Foreground Service + FusedLocation + геозоны + MapLibre/OSM).
- **Этап 7**: App Usage (`UsageStatsManager` + графики).
- **Этап 8**: Push-уведомления (FCM) и события (школа/дом, SOS, потеря связи, отзыв разрешений).
- **Этап 9–10**: Полная Android-интеграция с API, тестирование и инструкции по сборке APK.
