# Базовый уровень – Фаза 0

В этом файле фиксируется состояние репозитория до любых изменений. Все
данные собраны в момент выполнения заданий, описанных в *Homework*.

## Java
```
java version "17.0.12"
```

## Gradle
```
------------------------------------------------------------
Gradle 8.10
------------------------------------------------------------

Build time:    2024-08-14 11:07:45 UTC
Revision:      fef2edbed8af1022cefaf44d4c0514c5f89d7b78

Kotlin:        1.9.24
Groovy:        3.0.22
Ant:           Apache Ant(TM) version 1.10.14 compiled on August 16 2023
Launcher JVM:  17.0.12 (Oracle Corporation 17.0.12+8-LTS-286)
Daemon JVM:    C:\Program Files\Java\jdk-17 (no JDK specified, using current Java home)
OS:            Windows 10 10.0 amd64
```

## Сборка
BUILD SUCCESSFUL

## Отчёт о тестах
build/reports/tests/test/index.html

## Итоги
1 тест, 0 неудач, 0 ошибок

## Версии зависимостей
```
com.codeborne:selenide:7.18.2
org.junit.jupiter:junit-jupiter:6.1.3
org.junit.platform:junit-platform-launcher
```

## Состояние репозитория
- `.gitignore` содержит стандартные исключения для Gradle и IDE.
- В исходной дереве проекта один тестовый класс – `src/test/java/SearchTests.java`.

## .gitignore (частичный)
```
.gradle
build/
!gradle/wrapper/gradle-wrapper.jar
!**/src/main/**/build/
!**/src/test/**/build/
... (другие специфичные для IDE записи)
```

---
Все перечисленные значения отражают реальное состояние проекта на момент
сборки. При последующих изменениях документ следует обновлять.

## Фаза 1 — TestBase и воспроизводимость

### Что изменено

- Добавлен Gradle Wrapper (`gradlew`, `gradlew.bat`, `gradle/wrapper/gradle-wrapper.properties`).
- В `build.gradle` прописаны системные свойства `browser`, `headless`, `browserSize`.
- Создан класс `TestBase.java` в `src/test/java`, который инициализирует Selenide (browser, headless, browserSize, baseUrl) и закрывает драйвер после каждого теста.
- `SearchTests.java` теперь наследует `TestBase` и импортирует статические методы Selenide.

### Итоги

- Запуск `gradlew.bat test` прошёл успешно (BUILD SUCCESSFUL).
-- 1 тест, 0 неудач, 0 ошибок.
---
Фаза завершена, репозиторий готов к дальнейшим шагам.

## Фаза 2 — Ещё два теста

### Что изменено

- В `SearchTests.java` добавлены два теста (всего 3):
  - `searchResultLeadsToRepository` — поиск `selenide` в репозиториях,
    переход по ссылке на конкретный репозиторий `/selenide/selenide`
    (по `href`, без привязки к позиции в выдаче) и проверка
    `meta[name='octolytics-dimension-repository_nwo']` = `selenide/selenide`.
  - `searchWithImpossibleStarsFilterShowsEmptyState` — запрос
    `stars:<0` (логически невозможное число звёзд) и проверка сообщения
    `did not match any repositories` в `main`.
- Новые импорты: `attribute`, `visible` из `Condition`.

### Проверка сценариев в реальном UI (до написания кода)

- `github.com/search?q=selenide&type=repositories`: в `[data-testid='results-list']`
  есть ссылка `a[href='/selenide/selenide']`.
- Страница `github.com/selenide/selenide`: meta-тег
  `octolytics-dimension-repository_nwo` содержит `selenide/selenide`.
- `github.com/search?q=stars:<0&type=repositories`: `[data-testid='results-list']`
  отсутствует, в `main` есть текст `did not match any repositories`.
  Выбран `stars:<0` вместо случайной строки: пустая выдача
  гарантирована семантически, а не вероятностно.

### Итоги

- `gradlew.bat test` — BUILD SUCCESSFUL, 3 теста, 0 неудач, 0 ошибок.
- `gradlew.bat test -Dheadless=false --rerun-tasks` — BUILD SUCCESSFUL,
  3 теста, 0 неудач, 0 ошибок.
- Ограничения: github.com — внешний сервис, возможны HTTP 429
  при частых прогонах; паузы/ретраи не добавлялись.

## Фаза 3 — Page Object

### Согласованный стиль

- Стиль согласован с пользователем до реализации: fluent API,
  проверки в `should…`-методах страниц, `private final SelenideElement`-поля,
  имена методов — действия пользователя.
- Добавлен `pages.RepositoryPage` (согласовано отдельно): проверка
  meta `octolytics-dimension-repository_nwo` из теста перенесена
  в `shouldBeRepository`, чтобы локаторы не оставались в тестах.

### Что изменено

- `pages/SearchPage` — `open()`, `openResults(url)`, `searchFor(query)`.
- `pages/SearchResultsPage` — `shouldHaveResult`, `shouldBeEmpty`,
  `openResult(href)` (поиск ссылки по `href`, не по позиции).
- `pages.RepositoryPage` — `shouldBeRepository(nameWithOwner)`.
- Тесты перенесены в `package tests` (`tests/SearchTests.java`).
- `TestBase` перенесён в `package base`: наследование из именованного
  пакета невозможно для класса в default package.
- Локаторы, assertions и порядок проверок не менялись.
- Особенность: метод `open()` в `SearchPage` конфликтовал со
  статическим импортом `Selenide.open` — вызовы страниц
  квалифицированы как `Selenide.open(...)`.

### Итоги

- `gradlew.bat test` — BUILD SUCCESSFUL, `tests.SearchTests`,
  3 теста, 0 неудач, 0 ошибок.
- `gradlew.bat test -Dheadless=false --rerun-tasks` — BUILD SUCCESSFUL,
  3 теста, 0 неудач, 0 ошибок.
- Семантика идентична коммиту `7c00760` (до рефакторинга):
  те же локаторы, те же проверки, тот же порядок шагов.