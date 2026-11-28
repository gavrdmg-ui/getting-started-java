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