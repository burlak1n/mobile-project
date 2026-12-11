# Сценарии приёмки

Среда ручной проверки: Android-эмулятор или устройство с API 24+, чистый профиль приложения (данные очищены). Автотесты: `./gradlew testDebugUnitTest`. На машине подготовки JDK 17 и Android SDK отсутствуют, поэтому колонка «Выполнено вручную» везде «не выполнено», а автотесты ещё не запускались.

| № | Шаг | Ожидаемый результат | Автотест | Выполнено вручную |
|---|---|---|---|---|
| 1 | Открыть приложение впервые | Экран согласия; «Начать» недоступна, пока не отмечен чекбокс | `PorogViewModelTest.consentIsRequiredBeforeSession` | не выполнено |
| 2 | Отметить «Я согласен(на)», нажать «Начать» | Экран настройки: три оси, поле кода участника, «Начать сессию» | `PorogViewModelTest.consentIsRequiredBeforeSession` | не выполнено |
| 3 | Выбрать ось L, оставить код пустым, начать | Экран пробы: «Пара 1 из 30», два текста, две крупные кнопки | `PorogViewModelTest.consentIsRequiredBeforeSession` | не выполнено |
| 4 | Выбрать текст A, затем уверенность, затем «Дальше» | Появляется пара 2; время реакции и ответ сохранены; в UI нет дозы/стороны правки | `TrialUiStateTest.trialUiStateDoesNotLeakHiddenMeasurementFields`, `PorogViewModelTest.confidenceIsRequiredBeforeNextTrial` | не выполнено |
| 5 | Пройти сессию до конца, отвечая осмысленно | Экран результата: порог и CI **или** «порог не оценён» с причиной; число проб, разворотов, доля быстрых ответов | `EstimatorTest.recoveryOverTwoHundredSeedsMeetsAcceptanceRule`, `EstimatorTest.estimatedSessionHasThresholdAndInterval` | не выполнено |
| 6 | Ответить случайно (или всегда одну сторону) | «Порог не оценён», причина `NO_VARIATION` / `TOO_FEW_REVERSALS` / `OUT_OF_RANGE`; приложение не падает | `EstimatorTest.chanceRespondentIsNotEstimable` | не выполнено |
| 7 | Отвечать быстрее 300 мс на большинстве проб | «Порог не оценён», причина «слишком много очень быстрых ответов» | `EstimatorTest.inattentiveSessionIsNotEstimable` | не выполнено |
| 8 | Симулировать респондента с порогом 5.8 | «Порог не оценён», причина «вне проверяемого диапазона» | `EstimatorTest.highThresholdSimulationIsOutOfRange` | не выполнено |
| 9 | Прервать сессию кнопкой «Прервать сессию», подтвердить; вернуться в настройку | Прогресс сохранён, доступна «Продолжить» | `PorogViewModelTest.sessionIsPersistedAfterEveryTrialAndRestored` | не выполнено |
| 10 | Убить процесс (например, свайпом из недавних) и открыть снова | Сессия восстановлена, «Продолжить» ведёт к следующей пробе, а не к первой | `PorogViewModelTest.sessionIsPersistedAfterEveryTrialAndRestored` | не выполнено |
| 11 | На экране результата нажать «В историю» | История: дата, ось, порог/статус; кнопки экспорта и очистки | `PorogViewModelTest.completedSessionGoesToHistoryAndClearsActive` | не выполнено |
| 12 | Нажать «Поделиться» | Системный диалог с JSON-файлом, mime `application/json` | `SessionJsonTest.exportContainsSchemaTrialsSeedAndHiddenFields` | не выполнено |
| 13 | Нажать «Скопировать» | JSON в буфере обмена, всплывающее сообщение | `SessionJsonTest.exportContainsSchemaTrialsSeedAndHiddenFields` | не выполнено |
| 14 | Нажать «Очистить историю и данные», подтвердить | Экран согласия, история и активная сессия пусты, согласие отозвано | `PorogViewModelTest.clearRemovesEverythingAndRevokesConsent` | не выполнено |
| 15 | Ввести код «Иван Петров» и начать | Ошибка «До 32 символов, без пробелов, почты и имени»; сессия не начата | `PorogViewModelTest.invalidParticipantCodeIsRejected` | не выполнено |
| 16 | Открыть «Методику» с согласия и из настройки | Статический текст; «Назад» возвращает на исходный экран | нет (визуальная проверка) | не выполнено |
| 17 | Повернуть экран на пробе | Тексты и выбранная фаза не теряются (state в ViewModel) | нет (нужен инструментальный тест) | не выполнено |
| 18 | Проверить манифест и APK | Нет разрешений, `allowBackup=false`, нет сетевых вызовов | `PairsBankTest.assetContainsEnoughPairsForEveryAxisAndDose` (косвенно), ревью манифеста | не выполнено |

## Статус

- Автотесты: 58 тестов, 0 запусков (нет JDK 17 и Android SDK). Ожидаемый результат после установки: `BUILD SUCCESSFUL`, 58 тестов, 0 ошибок.
- Ручной прогон: не выполнялся. Скриншоты появятся в `demo/screenshots/` после прогона.
- Инструментальные (Compose UI) тесты не написаны: в задании достаточно JVM-тестов ключевого правила и ручной приёмки.
