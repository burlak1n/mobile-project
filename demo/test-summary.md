# Результат проверки

| Параметр | Значение |
|---|---|
| Дата | 2026-12-12, 00:09 MSK |
| Среда | macOS 27.2.1 arm64; Eclipse Temurin 17.0.21.1+2; Gradle 8.11.1; AGP 8.9.1; Kotlin 2.4.0; Android SDK platform 36; build-tools 36.0.0 и 35.0.0 |
| Команда | `./gradlew testDebugUnitTest assembleDebug --no-daemon` |
| Результат | **BUILD SUCCESSFUL in 8m 14s**, 58 тестов, 0 ошибок, 0 пропусков |
| APK | `app/build/outputs/apk/debug/app-debug.apk`, 10 326 596 байт |
| Эмулятор | `Small_Phone_API_35`, Android 15 (API 35), 720×1280, arm64-v8a |
| Ручной прогон | 2026-12-12 00:11–00:29: согласие → настройка → три сессии; две «не оценён», одна с порогом 2.60 (CI 2.45–2.75); история, «Поделиться», пауза, `am force-stop` и восстановление |
| Скриншоты | `demo/screenshots/01-consent.png` … `07-resume-after-kill.png` |
| CI | GitHub Actions, run `48880185883`, **success** (JDK 17, SDK 36) |

## Автотесты

| Файл | Тестов |
|---|---:|
| `domain/StaircaseTest` | 11 |
| `domain/PairSelectionTest` | 10 |
| `domain/EstimatorTest` | 12 |
| `data/PairsBankTest` | 7 |
| `data/SessionJsonTest` | 7 |
| `ui/PorogViewModelTest` | 9 |
| `ui/TrialUiStateTest` | 2 |
| **Итого** | **58, 0 ошибок** |

Отчёт: `app/build/reports/tests/testDebugUnitTest/index.html`. Ключевой тест `EstimatorTest.recoveryOverTwoHundredSeedsMeetsAcceptanceRule` прошёл: восстановление порога 2.5 на 200 сидах укладывается в правило ≥90% в пределах ±0.75 и MAE < 0.5.

## Ручной прогон

- Основной путь: согласие → локус → 16–30 проб → результат. Одна сессия дала порог **2.60 дозы**, 95% CI **2.45–2.75**, 16 проб, 8 разворотов.
- Граничный случай: при случайных/несогласованных ответах приложение вернуло **«порог не оценён»** с причиной «порог вне проверяемого диапазона доз» (26 и 23 пробы), без падения.
- Восстановление: после паузы и `am force-stop` приложение предложило «Продолжить» и сохранило прогресс.
- Экспорт: «Поделиться» открыл системный диалог с `porog-export.json`; сеть не использовалась.

## Замечания сборки

- Kotlin Gradle Plugin предупреждает, что Gradle 8.11.1 устареет в Kotlin 2.5.0 (нужен 8.14.4+). Сборка на 8.11.1 проходит.
- Предупреждение о версии XML Android SDK (v4) при старых command-line tools; на сборку не влияет.
- `libandroidx.graphics.path.so` не стрипается и пакуется как есть; на debug-сборку не влияет.

## Что не проверено

- Физическое устройство (только эмулятор API 35).
- Инструментальные Compose UI-тесты, lint, подпись release, Macrobenchmark.
- Тёмная тема и поворот экрана в ручном прогоне.
- CI на GitHub Actions (workflow добавлен; локальный прогон — источник результата выше).
