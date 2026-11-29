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

## Фаза 4 — Allure-отчёты

### Согласованные решения

- Два слоя разделены: **JVM-адаптеры** пишут `allure-results`,
  **CLI-генератор** собирает HTML. Версии слоёв независимы.
- JVM-адаптеры: `io.qameta.allure:allure-bom:3.1.1` (platform),
  `allure-jupiter`, `allure-selenide` —Allure Java 3.x
  валидирован против JUnit 6.1.x platform API (у нас JUnit 6.1.3);
  `allure-jupiter` — актуальный артефакт вместо снятого `allure-junit5`;
  `allure-selenide` target Selenide 7.x (у нас 7.18.2).
- Генератор: **Allure Report 2 CLI, версия 2.46.2**
  (`io.qameta.allure:allure-commandline`, Maven Central).
  Обоснование: Node.js/npm в окружении отсутствует, а Report 3 —
  npm-only; официальная документация подтверждает совместимость
  результатов Allure Java 3 с Report 2 и Report 3. Выбран Java-only
  стек. Артефакт — тонкий jar без main manifest, поэтому отчёт
  собирается через Gradle-таску `allureReport` (JavaExec,
  mainClass `io.qameta.allure.CommandLine`, classpath —
  configuration `allureCli` с транзитивными зависимостями).
- Шаги: **без `@Step` и без aspectjweaver** — `AllureSelenide`
  пишет каждый Selenide-шаг (open/setValue/click/should) в отчёт;
  именованные шаги для текущего объёма не оправдывают javaagent.

### Что изменено

- `build.gradle`: `ext` с версиями, configuration `allureCli`,
  зависимости `allure-bom`/`allure-jupiter`/`allure-selenide`,
  `systemProperty 'allure.results.directory' = 'build/allure-results'`,
  `doFirst { delete 'build/allure-results' }` в `test` (чистка перед
  прогоном), таска `allureReport`.
- `base/TestBase.java`: `SelenideLogger.addListener("allure",
  new AllureSelenide().screenshots(true).savePageSource(true))`
  в `@BeforeEach`, `removeListener` в `@AfterEach`.

### Проверки (фактические)

- `gradlew.bat test` — BUILD SUCCESSFUL, 3 теста, 0 падений;
  `build/allure-results` содержит 3 `-result.json`.
- `gradlew.bat allureReport` — «Report successfully generated»,
  `build/allure-report/summary.json`: `passed:3, total:3`,
  `plugin: "Allure2"`; в test-cases видны шаги Selenide-команд.
- Контролируемое падение (`shouldHaveResult("NO-SUCH-TEXT")`):
  тест FAILED, job failure; в `allure-results` появились
  `-attachment.png` (скриншот, 150 КБ) и `-attachment.html`
  (page source); в отчёте статус failed. Assertion возвращён,
  финальный прогон зелёный, отчёт перегенерирован с `--clean`.
- Замечание: `allureReport` пишет warning «Could not find config
  file config/allure.yml. Using the empty configuration» —
  косметическое, конфиг не требуется.

### Ограничения

- Node.js не установлен — Report 3 недоступен без отдельной
  установки; при переходе на Report 3 достаточно сменить
  генератор, результаты совместимы.
- Jar CLI не коммитится: разрешается через Maven/Gradle
  при каждом запуске таски.

## Фаза 5 — GitHub Actions

### Согласованные параметры

- События: `push` в master, `pull_request` в master,
  `workflow_dispatch` (для переопределяемых параметров).
- Allure-отчёт: только artifacts прогона (JUnit XML,
  allure-results, allure-report) — без GitHub Pages.
- Параметры: `workflow_dispatch` inputs `browser`
  (chrome/firefox), `headless`, `browserSize`; на push/PR
  используются defaults через `inputs.X || 'default'`.

### Что изменено

- `.github/workflows/tests.yml`: checkout → setup-java 17 →
  вывод версий браузеров/драйверов → `./gradlew test -D…` →
  `allureReport` (только если есть `allure-results/*.json`) →
  три upload-artifact шага с `if: always()` и проверками
  `hashFiles`. `permissions: contents: read`; Actions
  закреплены по SHA коммитов (checkout v6.0.3,
  setup-java v5.6.0, upload-artifact v4.6.2).
- `gradlew`: добавлен exec-бит (`100644 → 100755`) —
  иначе `./gradlew` не запускается на Linux-раннере.
- `gradle-wrapper.properties` + `gradlew`: Gradle 7.4.2 →
  **8.14.8**. Причина: на CI с JDK 21 сборка падала с
  `Unsupported class file major version 65` — Gradle 7.4.2
  не поддерживает Java 21. Версия 8.14.8 выбрана как зрелый
  патч-релиз линии 8.x (9.9.3 вышла накануне — слишком свежая).
- `build.gradle`: toolchain `JavaLanguageVersion` 21 → **17**.
  Локально установлен только JDK 17, CI ставит 17 через
  setup-java — единая воспроизводимая версия; Allure Java 3
  требует Java 17+, требование выполнено.

### Проверки в реальном GitHub CI

- Run на master (`45c76ea`, run 46153961062): **success**.
  Лог: Chrome 158.0.8127.36 + ChromeDriver 158.0.8127.36
  (версии совпадают, Selenium Manager не понадобился),
  Firefox 160.0.1 доступен; `BUILD SUCCESSFUL`, отчёт
  сгенерирован, все артефакты загружены.
  **`--no-sandbox` НЕ потребовался** — флаг не добавлялся,
  компромисс не применён.
- Контролируемое падение теста (PR #1, run 46154192674):
  `Run tests`=failure, `Generate Allure report`=success,
  все 3 артефакта загружены (junit-xml 3.5 КБ,
  allure-results 247 КБ, allure-report 1.4 МБ),
  job conclusion=**failure** — статус не замаскирован.
- Ошибка компиляции (PR #1, run 46154451789):
  `Run tests`=failure, `Generate Allure report`=skipped,
  upload allure-*=skipped (нет результатов — отчёт не
  генерируется, «0 тестов» не считается успехом),
  job conclusion=**failure**.
- Временная ветка `ci-failure-check` и PR #1 удалены
  после проверки.

### Ограничения и заметки

- Первый прогон (`d1a78c9`) упал на `Unsupported class file
  major version 65` — Gradle 7.4.2 + JDK 21; исправлено
  обновлением wrapper и toolchain (см. выше). План ранее
  указывал Gradle 8.10 — фактически wrapper был 7.4.2,
  расхождение зафиксировано.
- `upload-artifact` предупреждает о Node.js 20 deprecation —
  косметическое, на работу не влияет.
- Node.js в окружении нет — Allure Report 3 по-прежнему
  недоступен; в CI отчёт собирает тот же Report 2 CLI 2.46.2
  через `./gradlew allureReport`.
- `workflow_dispatch` проверен косвенно (run на push/PR);
  ручной запуск с inputs не выполнялся — при необходимости
  проверить через Actions → Run workflow.

## Фаза 6 — Telegram-уведомления

### Согласованные параметры

- Источник уведомлений: GitHub Actions (Jenkins — фаза 7).
- Исходы: **все** — шаг `if: always()`; внутри сообщения
  различаются «нет JUnit XML» (сборка упала до тестов) и
  «0 тестов».
- Secrets: `TELEGRAM_BOT_TOKEN`, `TELEGRAM_CHAT_ID`
  (Settings → Secrets → Actions). Значения в репозиторий
  и чат не передавались.
- Поведение при отсутствии secrets или ошибке API:
  **шаг падает** (exit 1) — осознанный выбор пользователя.
  Внимание: пока secrets не добавлены, notify-шаг будет
  красным на каждом прогоне.
- Реализация: `ci/TelegramNotifier.java` — single-file
  Java-программа (JDK 11+), ноль зависимостей; запуск
  `java ci/TelegramNotifier.java build/test-results/test`.
  Python/node в локальном окружении отсутствуют — Java
  работает и локально (JDK 17), и в CI.

### Что изменено

- `ci/TelegramNotifier.java`: парсит `*.xml` из
  `build/test-results/test` (JUnit XML, `javax.xml` +
  anti-XXE фичи), суммирует `tests/failures/errors/skipped`
  по `testsuite` без двойного счёта вложенных suite;
  собирает сообщение (проект, CI, branch@sha, статус job,
  total/passed/failed/errors/skipped, ссылка на run);
  POST `sendMessage` через `java.net.http`, timeout 15 с;
  проверяет HTTP 200 и `"ok":true`; токен и chat_id не
  логируются (URL с токеном не печатается, в лог идут
  только HTTP-код и error_code/description).
- `ci/MockTelegramApi.java`: локальный mock Bot API
  (`com.sun.net.httpserver`), режимы `ok|http500|okfalse|
  slow`; только для офлайн-проверки, в CI не используется.
- `ci/fixtures/junit/{all-pass,mixed,broken,empty}/`:
  JUnit XML fixtures (несколько suite, `testsuites`-обёртка,
  failure/error/skipped, битый XML, пустой каталог).
- `.github/workflows/tests.yml`: шаг `Notify Telegram`
  (`if: always()`) с env из `secrets.*` и `github.*`.
  Позже добавлен input `telegramNotify` (workflow_dispatch,
  default `true`): `false` отключает шаг; на push/PR
  inputs отсутствуют → уведомление отправляется всегда.

### Проверки без реальной отправки (mock HTTP)

Все запуски — `java ci/TelegramNotifier.java <fixture>`
против `MockTelegramApi` на `TELEGRAM_API_BASE=http://127.0.0.1:18099`:

- all-pass: отправлено, `total=3 passed=3` — OK.
- mixed (2 файла, `testsuites` + вложенные suite):
  `total=7 passed=4 failed=1 errors=1 skipped=1` — без
  двойного счёта — OK.
- broken (1 валидный + 1 битый XML): counts валидного
  файла + `Warning: 1 result file(s) could not be parsed` — OK.
- empty dir и несуществующий каталог: сообщение
  «no JUnit XML results found — build likely failed
  before tests ran» — OK.
- Без secrets: `ERROR: ... not configured`, exit 1 — OK.
- HTTP 500: `ERROR: Telegram API HTTP 500`, exit 1 — OK.
- `ok=false`: `ERROR: ... ok=false (error_code=400)
  (description=mock bad request)`, exit 1 — OK.
- timeout (mock sleep 20s > timeout 15s):
  `ERROR: ... timed out after PT15S`, exit 1 — OK.
- Исходный failure не маскируется: шаг notify идёт
  последним с `if: always()`; при упавших тестах job
  уже failure; ошибка notify на зелёном прогоне уронит
  job — поведение согласовано («fail шага»).

### Ограничения

- Реальная отправка проверена после добавления secrets:
  run 46248408842 (push `6888d3a` в master) — job **success**,
  шаг `Notify Telegram` success, в логе `Telegram notification
  sent` (печатается только после `ok:true` от Bot API);
  secrets в логе замаскированы `***`. Фактическое сообщение
  доставлено в Telegram-чат пользователя.
- `job.status` в GitHub Actions принимает значения
  success/failure/cancelled — cancelled-исходы
  уведомляются так же (шаг `always()`).

## Итерация — публикация Allure-отчёта в GitHub Pages

### Согласованные решения

- Триггер: только `push` в `master`; деплой **независимо от
  результата тестов** (отчёт с падениями тоже публикуется).
- Сайт публичный (репозиторий публичный) — согласовано.
- Отчёт на сайте отражает последний прогон master.

### Что изменено

- `.github/workflows/tests.yml`:
  - job `ui-tests`: output `report` (шаг `Check Allure report
    availability`, `if: always()`) — деплой только при
    реально сгенерированном `index.html`.
  - job `deploy-report`: `needs: ui-tests`,
    `if: always() && github.ref == 'refs/heads/master' &&
    github.event_name == 'push' && needs.ui-tests.outputs.report
    == 'true'`; `environment: github-pages`; permissions
    `pages: write`, `id-token: write`, `contents: read`.
    Шаги: download-artifact v6.0.0 → configure-pages v5.0.0 →
    upload-pages-artifact v4.0.0 → deploy-pages v5.0.1
    (все по SHA).
- Настройки репозитория через API:
  - Pages `build_type`: `legacy` (branch master) → `workflow`.
  - Environment `github-pages` уже существовал с custom
    branch policy = только `master` — деплой из других
    веток заблокирован на уровне environment (проверено
    через API, менять не потребовалось).

### Проверки (фактические)

- Run 46248996916 (push `b7b08ec`): оба job **success** —
  `ui-tests` и `deploy-report` (Download/Configure/Upload/
  Deploy — все success).
- `https://gavrdmg-ui.github.io/getting-started-java/` →
  HTTP 200, `<title>Allure Report`; `summary.json`:
  `passed:3, total:3` — на сайте актуальный отчёт.

### Ограничения

- Деплой только с master: push в другие ветки и PR
  отчёт на Pages не обновляют (согласовано).
- При ошибке сборки (нет `index.html`) deploy-report
  пропускается — сайт сохраняет предыдущий отчёт.

## Фаза 7 — Jenkins Pipeline

### Согласованные параметры

- Jenkins: `https://jenkins.qa.guru/`, доступ по API
  (логин `rdilor` + token из файла вне репозитория).
- Job: `rdilor-getting-started-java` (pipeline из SCM,
  `Jenkinsfile`, ветка `*/master`), создан через API
  по образцу существующих job'ов.
- Агент: label `java-jdk21` (JDK 21 Temurin, root,
  Debian 13, без браузера и без docker CLI).
- Allure: **Allure Jenkins plugin 3.0.0** (уже установлен),
  генерация через `allure` step, `allureVersion: '2'` —
  использует настроенную глобальную установку
  `AllureCommandlineInstallation` (Allure CLI 2.32.0).
- Статусы: падение тестов = **FAILURE** (естественный
  результат упавшего stage); UNSTABLE не используется.
- UNSTABLE vs FAILURE: junit/allure не меняют статус
  (`resultPolicy: LEAVE_AS_IS`, `reportBuildPolicy: ALWAYS`).

### Что изменено

- `Jenkinsfile` (declarative): agent `java-jdk21`,
  parameters BROWSER(chrome/firefox)/HEADLESS/BROWSER_SIZE;
  stage `Prepare browser` — `apt-get install chromium
  chromium-driver` + symlink `google-chrome → chromium`
  (firefox → `firefox-esr`, не проверено);
  stage `UI tests` — `./gradlew clean test` с `-D` параметрами
  и `-DjavaToolchainVersion=21 -Dchromeoptions.args=
  --no-sandbox,--disable-dev-shm-usage` (только chrome;
  --no-sandbox — осознанный компромисс: агент=root в
  контейнере, sandbox Chrome не стартует);
  post{always}: junit (если есть XML), allure step
  (если есть results), archiveArtifacts, Telegram notify
  через `ci/TelegramNotifier.java`; **обновлено**: вместо
  `withCredentials` telegram-параметры передаются как
  параметры сборки — `TELEGRAM_BOT_TOKEN` и
  `TELEGRAM_CHAT_ID` (оба string; password-параметр
  отдаёт `hudson.util.Secret`, который нельзя
  развернуть в sandboxed pipeline — значение было бы
  видно только как маска, поэтому выбран string;
  компромисс: токен виден в параметрах job'а).
  Позже добавлен choice-параметр `TELEGRAM_NOTIFY`
  (true/false, default `true`) — `false` отключает
  уведомление без запуска тестов заново.
  Пустые параметры → notify пропускается с warning;
  ошибка отправки → build FAILURE (согласованная
  семантика). Credentials в Jenkins не требуются.
- `build.gradle`: toolchain версия параметризована
  `-DjavaToolchainVersion` (default 17); проброс
  `chromeoptions.args` в тестовую JVM при наличии.

### Найденные и исправленные проблемы (реальные прогоны)

- Build #1: `-D` аргументы были на отдельных строках sh —
  shell исполнял их как отдельные команды; исправлено
  на одну строку (`0acb6e7`).
- Build #4: при ошибке компиляции `post` брал **протухшие**
  `allure-results`/`test-results` из workspace — добавлен
  `gradlew clean` (`8e556e6`), build #5 подтвердил:
  «No JUnit XML results», «No Allure results».
- Агент без браузера → установка chromium в Prepare stage.
- Toolchain 17 vs агент JDK 21 → `-DjavaToolchainVersion=21`.

### Проверки на реальном агенте

- Build #2 (master, success-тесты): тесты **3/3 passed**,
  Chromium 156.0.8078.114 + ChromeDriver 156.0.8078.114,
  `BUILD SUCCESSFUL`; junit recorded; Allure report
  сгенерирован плагином и заархивирован. Build FAILURE
  только из-за отсутствия credentials telegram-*.
- Build #3 (сломанный assertion, temp-ветка): FAILURE,
  3 tests / 1 failed, junit + Allure report + архивы
  сохранены — диагностика при падении есть.
- Build #4→#5 (ошибка компиляции): FAILURE; после clean —
  корректные «No JUnit XML results»/«No Allure results».
- Temp-ветка `temp-jenkins-failure-check` удалена,
  job возвращён на `*/master`.

### Ограничения

- Реальная Telegram-отправка из Jenkins проверена
  (build #11, параметры переданы): notifier выполнился,
  но `api.telegram.org` **недоступен с агента** —
  connect timeout 15s → build FAILURE. Сетевая
  недоступность контура qa.guru, не ошибка кода
  (неверные креды дали бы HTTP-ошибку). Решение
  пользователя: оставить как есть.
- Allure-отчёт генерирует плагин Allure CLI **2.32.0**
  (не наша 2.46.2) — результаты Allure Java 3
  совместимы, но версии генераторов различаются.
- `firefox` параметр реализован (`firefox-esr`), но не
  проверен реальным прогоном.
- Прогон build #6 (финальный, master) — тесты SUCCESS,
  FAILURE только из-за отсутствия telegram-кредов;
  после перевода на параметры сборки — build #10 упал на
  `Secret.trim()` (password-параметр → `hudson.util.Secret`),
  исправлено переходом на `string` (`622dfe1`),
  build #11: тесты SUCCESS, notify выполнился, но
  `api.telegram.org` недоступен с агента (timeout 15s).

## Финал — mini-review

- Чистый checkout: `git clone` → `./gradlew test` →
  BUILD SUCCESSFUL, 3 tests / 0 failures / 0 errors
  (15 мин, включая скачивание зависимостей).
- Git-аудит: 23 отслеживаемых файла; `build/`,
  `allure-results`, секретов и временных файлов нет;
  токены только через `secrets.*` (GitHub) и параметры
  сборки (Jenkins).
- Статусы CI проверены реальными прогонами: GitHub
  Actions — success / падение теста / ошибка компиляции;
  Jenkins — success / падение assertion / ошибка
  компиляции / отсутствие результатов / ошибка notify.

### Проверено

- Локально: все тесты, Allure-отчёт, контролируемое
  падение с вложениями, TelegramNotifier на mock API
  (success/failure/timeout/битый XML/нет секретов).
- GitHub Actions: зелёный прогон, падение тестов,
  ошибка компиляции, артефакты, Pages-деплой,
  реальная Telegram-отправка.
- Jenkins: реальный агент `java-jdk21`, Chromium 156,
  junit + Allure plugin + архивы, failure-сценарии.

### Непроверенное / ограничения

- Telegram-отправка из Jenkins — `api.telegram.org`
  недоступен с агента (сетевая блокировка контура).
- Jenkins `BROWSER=firefox` — не прогонялся.
- Jenkins notify с пустыми параметрами — логика skip
  написана, но не прогонялась отдельно (build #11 шёл
  с заполненными параметрами).
- `workflow_dispatch` inputs в GitHub Actions — не
  запускались вручную.
- Прогон build #6 (финальный, master) — см. статус
  последнего build job'а `rdilor-getting-started-java`.