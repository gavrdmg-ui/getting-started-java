# Сдача: AI-first развитие UI-проекта

## 1. Репозиторий

https://github.com/gavrdmg-ui/getting-started-java

## 2. Коммиты по фазам

| Фаза | Коммиты |
|---|---|
| 0–1 (baseline, Gradle Wrapper, TestBase) | `12e1c92`, `b692ed2`, `dfc3c91`, `9640eff` |
| 2 (два детерминированных теста) | `7c00760` |
| 3 (Page Object) | `92a451b` |
| 4 (Allure-отчёты) | `dde8c05` |
| 5 (GitHub Actions) | `d1a78c9`, `45c76ea`, `0eb9bb4` |
| Pages (публикация Allure-отчёта) | `b7b08ec`, `b178c5f` |
| 6 (Telegram-уведомления) | `6888d3a`, `8b1c3fa` |
| 7 (Jenkins Pipeline) | `e23a1a9`, `0acb6e7`, `8e556e6`, `73143e2`, `c7d0000`, `622dfe1`, `aac8914`, `16b1557` |

## 3. Реальные запуски

- **GitHub Actions**: https://github.com/gavrdmg-ui/getting-started-java/actions
  - run `46153961062` — успешный прогон (push в master);
  - run `46248408842` — прогон с реальной Telegram-отправкой;
  - run `46248996916` — деплой Allure-отчёта в GitHub Pages;
  - контролируемые падения: PR с упавшим тестом и PR с ошибкой компиляции (ветки удалены после проверки).
- **Allure-отчёт**: https://gavrdmg-ui.github.io/getting-started-java/
- **Jenkins**: job `rdilor-getting-started-java` на https://jenkins.qa.guru/
  - build #2 — успех (3/3 теста, Chromium 156, junit + Allure + архивы);
  - build #3 — падение assertion (temp-ветка, удалена);
  - build #5 — ошибка компиляции («No JUnit XML results»);
  - build #11 — notify выполнился, но `api.telegram.org` недоступен с агента (timeout).

## 4. Пример Telegram-сообщения

Формат сообщения (без секретов):

```
Проект: getting-started-java
CI: GitHub Actions
master @ 6888d3a1275d
Status: success
Tests: total=3 passed=3 failed=0 errors=0 skipped=0
https://github.com/gavrdmg-ui/getting-started-java/actions/runs/46248408842
```

## 5. План

Актуальный план со статусами фаз, проверками и ограничениями:
`docs/plans/plan.md`.

## 6. Ретроспектива: где AI ошибся и как это заметили

AI несколько раз выдавал «правдоподобный, но нерабочий» конфиг —
и каждый раз это ловила реальная проверка, а не чтение кода:

1. **Gradle wrapper 7.4.2 + Java 21** → CI упал с
   `Unsupported class file major version 65`.
   Поймал первый же реальный прогон в GitHub Actions.
   Раньше поймать могла проверка матрицы «версия Gradle × версия Java»
   по release notes до написания workflow.
2. **`-D` аргументы на отдельных строках sh в Jenkinsfile** →
   shell исполнял их как отдельные команды.
   Поймал build #1. Проверка: `sh -n` / локальный запуск
   скрипта до пуша в Jenkins.
3. **Протухшие `build/` результаты между сборками** → сборка
   с ошибкой компиляции опубликовала чужой JUnit/Allure.
   Поймал build #4. Проверка: сценарий «compile error после
   успешного прогона» на temp-ветке.
4. **Toolchain mismatch** (проект = Java 17, агент = JDK 21) →
   ранние сборки падали. Поймал лог агента.
   Проверка: `java -version` на агенте до выбора toolchain.
5. **`password()` параметр Jenkins** → `hudson.util.Secret`
   нельзя развернуть в sandboxed pipeline, `.trim()` упал.
   Поймал build #10. Проверка: документация Declarative →
   осознанный выбор `string` с задокументированным компромиссом.
6. **`allure-commandline` jar без main manifest** →
   `java -jar` не работает. Поймал локальный запуск.
   Проверка: `unzip -p META-INF/MANIFEST.MF` до выбора
   способа генерации.
7. **`api.telegram.org` недоступен с Jenkins-агента** →
   timeout, а не ошибка кредов. Поймал реальный прогон #11.
   Проверка: `curl` к API с агента на этапе согласования —
   сэкономило бы цикл «неверные секреты?».

Общий вывод: ни одна ошибка не была замечена по принципу
«написал = работает» — все пойманы фактическими прогонами
в целевом окружении. Самые дорогие ошибки возникали там,
где локальное окружение отличалось от CI (версия JDK,
семантика shell, сетевые ограничения агента).
