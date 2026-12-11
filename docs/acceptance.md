# Сценарии приёмки

Среда ручной проверки: эмулятор `Small_Phone_API_35` (Android 15, API 35, 720×1280, arm64). Автотесты: `./gradlew testDebugUnitTest` — 58 тестов, 0 ошибок (2026-12-12). Колонка «Выполнено вручную» заполнена по фактическому прогону; где шаг не выполнялся, так и указано.

| № | Шаг | Ожидаемый результат | Автотест | Выполнено вручную |
|---|---|---|---|---|
| 1 | Открыть приложение впервые | Экран согласия; «Начать» недоступна, пока не отмечен чекбокс | `PorogViewModelTest.consentIsRequiredBeforeSession` | да (`01-consent.png`) |
| 2 | Отметить «Я согласен(на)», нажать «Начать» | Экран настройки: три оси, поле кода участника, «Начать сессию» | `PorogViewModelTest.consentIsRequiredBeforeSession` | да (`02-setup.png`) |
| 3 | Выбрать ось L, оставить код пустым, начать | Экран пробы: «Пара 1 из 30», два текста, две крупные кнопки | `PorogViewModelTest.consentIsRequiredBeforeSession` | да (`03-trial.png`) |
| 4 | Выбрать текст A, затем уверенность, затем «Дальше» | Появляется пара 2; время реакции и ответ сохранены; в UI нет дозы/стороны правки | `TrialUiStateTest.trialUiStateDoesNotLeakHiddenMeasurementFields`, `PorogViewModelTest.confidenceIsRequiredBeforeNextTrial` | да |
| 5 | Пройти сессию до конца, отвечая осмысленно | Экран результата: порог и CI **или** «порог не оценён» с причиной; число проб, разворотов, доля быстрых ответов | `EstimatorTest.recoveryOverTwoHundredSeedsMeetsAcceptanceRule`, `EstimatorTest.estimatedSessionHasThresholdAndInterval` | да: порог 2.60, CI 2.45–2.75, 16 проб (`04-result-estimated.png`) |
| 6 | Ответить случайно (или всегда одну сторону) | «Порог не оценён», причина `NO_VARIATION` / `TOO_FEW_REVERSALS` / `OUT_OF_RANGE`; приложение не падает | `EstimatorTest.chanceRespondentIsNotEstimable` | да: «вне диапазона доз», 26 и 23 пробы (`05-result-not-estimated.png`) |
| 7 | Отвечать быстрее 300 мс на большинстве проб | «Порог не оценён», причина «слишком много очень быстрых ответов» | `EstimatorTest.inattentiveSessionIsNotEstimable` | нет (только автотест) |
| 8 | Симулировать респондента с порогом 5.8 | «Порог не оценён», причина «вне проверяемого диапазона» | `EstimatorTest.highThresholdSimulationIsOutOfRange` | нет (только автотест) |
| 9 | Прервать сессию кнопкой «Прервать сессию», подтвердить; вернуться в настройку | Прогресс сохранён, доступна «Продолжить» | `PorogViewModelTest.sessionIsPersistedAfterEveryTrialAndRestored` | да |
| 10 | Убить процесс (например, свайпом из недавних) и открыть снова | Сессия восстановлена, «Продолжить» ведёт к следующей пробе, а не к первой | `PorogViewModelTest.sessionIsPersistedAfterEveryTrialAndRestored` | да: `am force-stop` + запуск (`07-resume-after-kill.png`) |
| 11 | На экране результата нажать «В историю» | История: дата, ось, порог/статус; кнопки экспорта и очистки | `PorogViewModelTest.completedSessionGoesToHistoryAndClearsActive` | да (`06-history.png`) |
| 12 | Нажать «Поделиться» | Системный диалог с JSON-файлом, mime `application/json` | `SessionJsonTest.exportContainsSchemaTrialsSeedAndHiddenFields` | да: диалог «Sharing 1 file / porog-export.json» |
| 13 | Нажать «Скопировать» | JSON в буфере обмена, всплывающее сообщение | `SessionJsonTest.exportContainsSchemaTrialsSeedAndHiddenFields` | нет |
| 14 | Нажать «Очистить историю и данные», подтвердить | Экран согласия, история и активная сессия пусты, согласие отозвано | `PorogViewModelTest.clearRemovesEverythingAndRevokesConsent` | нет |
| 15 | Ввести код «Иван Петров» и начать | Ошибка «До 32 символов, без пробелов, почты и имени»; сессия не начата | `PorogViewModelTest.invalidParticipantCodeIsRejected` | нет (только автотест) |
| 16 | Открыть «Методику» с согласия и из настройки | Статический текст; «Назад» возвращает на исходный экран | нет (визуальная проверка) | нет |
| 17 | Повернуть экран на пробе | Тексты и выбранная фаза не теряются (state в ViewModel) | нет (нужен инструментальный тест) | нет |
| 18 | Проверить манифест и APK | Нет разрешений, `allowBackup=false`, нет сетевых вызовов | `PairsBankTest.assetContainsEnoughPairsForEveryAxisAndDose` (косвенно), ревью манифеста | да: сборка APK и ревью манифеста |

## Статус

- Автотесты: **58 тестов, 0 ошибок**, `BUILD SUCCESSFUL in 8m 14s` (2026-12-12).
- Ручной прогон: выполнен на эмуляторе API 35; скриншоты — `demo/screenshots/01–07`.
- Не выполнено вручную: быстрые ответы, порог 5.8, «Скопировать», очистка данных, экран методики, поворот экрана; эти шаги покрыты автотестами или остаются на следующий прогон.
- Инструментальные (Compose UI) тесты не написаны: в задании достаточно JVM-тестов ключевого правила и ручной приёмки.
