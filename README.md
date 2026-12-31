# Kimi Morphe Patches

> ⚠️ **Тестовый репозиторий (предрелизы):** патчи находятся в активной разработке и проверке.

Патчи Morphe для **Kimi (`com.moonshot.kimichat`)** (версии `3.2.5`, `3.2.6`).

## Доступные патчи (v1.2.0)

- **Chat wallpaper** — кастомные обои чата (выбор картинки, подгонка Cover/Contain/Fill, ползунок видимости в меню Morphe).
- **Morphe settings** — отдельное меню настроек Morphe (открывается через ярлык при долгом нажатии на иконку Kimi), не дублирует настройки Kimi.
- **Animated reply text wave** — переливающийся эффект текста сообщений в чате с выбором скорости (Медленно / Обычная / Быстро) в меню Morphe.
- **GmsCore support (MicroG)** — вход через Google-аккаунт с помощью MicroG / Morphe MicroG (с подменой подписи и поддержкой Credential Manager).
- **Remove Pairip protection** — отключает проверку лицензии Google Play Pairip, чтобы пропатченный `.apkm` запускался без сбоев.
- **Disable telemetry and analytics** — отключает сбор аналитики и краш-репортов Firebase / Google Analytics / Crashlytics / Sessions.
- **Disable Play Store updates** — предотвращает принудительное обновление через Google Play.
- **Override certificate pinning** — позволяет инспектировать сетевой трафик через прокси.

## Подключение в Morphe

Добавь источник в Morphe Manager:
`https://raw.githubusercontent.com/ferhadnecef/morphe-kimi/main/patches-bundle.json`
