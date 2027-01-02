[English](../en/troubleshooting.md) | **Русский**

# Устранение неполадок

Сообщения, которые раннер пишет в консоль, и что с ними делать. Сама конфигурация описана в
[config_example.md](config_example.md), действия — в [actions.md](actions.md).

## Contents (Содержание)

- [Запуск не начинается](#запуск-не-начинается)
- [Конфигурация читается с предупреждением](#конфигурация-читается-с-предупреждением)
- [Шаг падает со статусом BROKEN](#шаг-падает-со-статусом-broken)
- [Шаг падает со статусом FAILED](#шаг-падает-со-статусом-failed)
- [Тест прерван ошибкой](#тест-прерван-ошибкой)
- [В отчёты ничего не записывается](#в-отчёты-ничего-не-записывается)
- [Мобильные устройства](#мобильные-устройства)
- [Скриншоты и сравнение](#скриншоты-и-сравнение)
- [Логи](#логи)

## Запуск не начинается

Раннер останавливается до тестов, когда конфигурацию или репортёры не удаётся подготовить.

| Сообщение в логе | Причина и что делать |
|------------------|----------------------|
| `An error occurred while reading the config` | Файл конфигурации отсутствует или не является корректным JSON. Имя файла печатает строка `The settings from the "..." file are used`; файл должен быть ресурсом в classpath, по умолчанию `src/main/resources/configuration.json` |
| `JSONObject["..."] not found.` | Отсутствует обязательный параметр конфигурации, сообщение его называет. Обязательные параметры перечислены в [config_example.md](config_example.md) |
| `Failed to load resource: js/before_screenshot.js` | В ресурсах отсутствует файл настроек `executeJavaScriptBeforeScreenshot` или `executeJavaScriptAfterScreenshot` |
| `Could not find class 'driver.web.WebDriver'` | Неверно значение `Main.driverImpl`. Доступные драйверы: `driver.web.WebDriver`, `driver.mobile.AndroidAppiumDriver` и `driver.mobile.IOSAppiumDriver` |
| `Unable to find TestList` | Отсутствует класс списка тестов. `Main.testSource` — это класс, реализующий `test.TestList` |
| `Database Reporter config must contain "projectId"` | В блоке `DatabaseReporter` нет `projectId` |
| `Invalid "projectId" value in Database Reporter config` | Значение `projectId` не является UUID |
| `Project not found: ...` | Проект не существует в базе данных приложения отчётов: сначала создайте его там, раннер проекты не создаёт |
| `An error occurred while preparing the reporters` | Репортёра не удалось подготовить: каталог отчёта создать нельзя или база данных недоступна |

Примечания:

- раннер падает при старте, когда параметры репортёров неверны: блоки репортёров, не перечисленных в
  `Main.reporterImpl`, не читаются, поэтому неверный блок выключенного репортёра не останавливает запуск;
- ошибка шага запуска печатается с трассировкой исключения: последние строки трассировки называют параметр и
  файл.

## Конфигурация читается с предупреждением

Запуск продолжается со значением, которое раннер выбрал сам.

| Сообщение в логе | Что делает раннер |
|------------------|-------------------|
| `Invalid value "..." of the parameter errorScreenshotFormat. The format WebP is used` | Формат заменяется на `WebP` |
| `Value ... of the parameter errorScreenshotQuality is out of range 10-100. The quality ... is used` | Качество ограничивается ближайшей границей |
| `Parameter currentScreenshotDir is deprecated, use actualScreenshotDir` | Старое имя параметра принимается, новое имя используется, когда заданы оба |
| `Invalid logging level specified ("..."). The logging level will be set to "WARN".` | Сообщение называет `WARN`, используемый уровень остаётся `INFO`: задайте `DEBUG`, `INFO`, `WARN` или `ERROR` |
| `Database Reporter config is not specified` | Репортёр включён в `Main.reporterImpl` без блока `DatabaseReporter`, запуск падает, когда репортёр подготавливается |
| `Nested elements are supported only when using XPath` | Вложенные элементы `PageElements` с другим типом локатора пропускаются |
| `An element named '...' already exists` | Повторяющееся имя в `PageElements` пропускается, сохраняется первый элемент |
| `Duplicate step ID: ...` | Два шага одного теста имеют одинаковый идентификатор, в отчёте побеждает последний |

## Шаг падает со статусом BROKEN

`BROKEN` означает, что действие выполнить не удалось, сообщение шага есть в отчёте.

| Сообщение шага | Причина и что делать |
|----------------|----------------------|
| `The page did not load in the allotted time` | `checkLoadPage` не нашёл идентификатор страницы: страница не открыта или прелоадер всё ещё показан. Проверьте идентификатор страницы, блок `PreloaderElements` и `pageLoadTimeout`; `skipPreloaderCheck()` пропускает прелоадер для одного шага |
| `The current URL does not match the reference one` | Страница открыта по другому URL. Проверьте `WebDriver.url` и `PageData.urlPath` |
| `Page URL not specified` | У страницы нет `urlPath`, а `WebDriver.url` пуст |
| `Element locator not specified` | Локатор элемента — пустая строка, часто потому что не переданы аргументы локатора |
| `The current page is not set` | Устаревший вызов по имени элемента используется до того, как `openBrowser`, `setPage` или `checkLoadPage` задали страницу |
| `The element "..." is not set on the page "..."` | Имени элемента нет в `PageData.elements` текущей страницы |
| `The baseline screenshot is missing` | Эталонное изображение шага не найдено, см. [Работа с эталонными изображениями](screenshots.md#работа-с-эталонными-изображениями) |
| `The paths to the screenshots are not specified` | `baselineScreenshotDir` или `actualScreenshotDir` пуст |
| `Error comparing screenshots: ...` | Ошибка при чтении или сравнении изображений, сообщение содержит подробности |
| `Database "..." is missing from the config` | Имени базы данных `executeSql` нет в `DatabaseList` |
| `SQL query returned no results` | Задан `resultAlias`, а запрос не вернул строк |
| `SQL Execution Error: ...` | Запрос не выполнен, сообщение содержит ошибку JDBC-драйвера |
| `User ... is missing from the config` | Имени пользователя `importUser` нет в `UserList` |
| `No match found for the pattern "..."` | `getUrlValue` с шаблоном не нашёл шаблон в URL |
| `Error getting URL: ...` | `getUrlValue` используется на мобильном драйвере: текущий URL доступен только в вебе |
| `Error when clicking on element: ...` и другие `Error ...` действия | Драйвер не выполнил операцию: элемент не найден за `elementTimeout`, элемент перекрыт или сессия не открыта |
| `Failed to create driver session` | Сессию драйвера создать не удалось: сервер Selenium или сервер Appium недоступен, capabilities не приняты |

Примечания:

- сообщение шага есть в отчёте и в консоли, полная трассировка — в отчёте неуспешного шага;
- шаг сравнения не останавливает тест, остальные шаги со статусом `BROKEN` в блоке `steps` его останавливают;
- `Element locator not specified` обычно является следствием отсутствующего `locatorArgument`: элементу с `%s`
  в локаторе нужны его аргументы в каждом вызове, вызов без аргументов оставляет плейсхолдер, и локатор не
  пуст, но ни с чем не совпадает.

## Шаг падает со статусом FAILED

`FAILED` означает, что проверка шага не прошла.

| Сообщение шага | Причина и что делать |
|----------------|----------------------|
| `The element is missing from the page, although it should be present` | `isExist` не нашёл элемент за `elementTimeout`. Проверьте локатор, прокрутку и `waitAtMostMillis` |
| `The element is present on the page, although it should be missing` | `isNotExist` нашёл элемент: он всё ещё на странице или это другой элемент с тем же локатором |
| `The actual screenshot does not match the baseline` | Различие больше `allowableDifference`, изображение с различиями показывает изменённые пиксели. Игнорируйте динамические области или примите новое эталонное изображение |
| `Checking the value of element "..."` со значением, которое отличается | `checkElementValue` прочитал другое значение. Используйте `waitForExpectedValue()` для значения, которое появляется позже, `regexMode()` для изменяющегося значения |
| `The element is disabled, although it was expected to be enabled` / `The element is enabled, although it was expected to be disabled` | `isEnabled` и `isDisabled` обнаружили другое состояние элемента |
| `Checking the input field "..."` с сообщением о длине, символах или шаблоне | `checkInputField` обнаружил, что поле обрезает разрешённые символы, принимает запрещённые или не соответствует шаблону |
| `The alert does not contain the text "..."` / `Alert text "..." does not match expected "..."` | `checkAlertText` обнаружил другой текст оповещения |
| `The current location point is ... m away from the expected location` | Расстояние между текущим и ожидаемым местоположением больше `maxDistanceInMeters` |
| `Failed to find window to switch` / `Could not find window to close` | `switchToWindow` или `closeWindow` не нашли окно с URL страницы |
| `The application is not installed on the device` | `isAppInstalled` не нашёл приложение из capabilities или из `bundleId` |

## Тест прерван ошибкой

`Error` не преобразуется в статус шага: тест прерывается в этом месте, его репортёры завершаются, а
следующий тест запуска продолжает выполняться.

| Ошибка | Причина и что делать |
|--------|----------------------|
| `NotImplementedError: An operation is not implemented: Not yet implemented` | Действие не реализовано активным драйвером: `setSelectValue` и `navigateBack` в iOS, `setSelectValue` в Android, веб-действия на мобильном драйвере и мобильные действия на веб-драйвере, см. [Ограничения и примечания](actions.md#ограничения-и-примечания) |
| `NotImplementedError: Method not implemented for this driver instance` | Действию нужна операция драйвера, которой у драйвера нет, например `getCurrentUrl()` на мобильном драйвере, когда `checkLoadPage` падает на странице с `urlPath` |
| `NoDeviceException: No devices available` | Ни одно из устройств `devices` конфигурации не свободно: запуск ждёт устройство 30 минут и падает, когда ни одно не возвращено. Проверьте серверы Appium и число потоков |
| `ClassNotFoundException: Unable to find ...` | Класс списка тестов из `Main.testSource` не найден: проверьте значение параметра и пакет класса |
| `ClassNotFoundException` или `NoSuchMethodException` теста | Класс из `TestList` не найден или не имеет конструктора без параметров |
| `NullPointerException` и другие ошибки кода теста | Ошибка в коде теста: page object не создан, значения хранилища отсутствуют. Проверьте трассировку запуска |

Примечания:

- сообщение `NotImplementedError` называет метод: `An operation is not implemented: ...` для `TODO(...)`
  драйвера, `Method not implemented for this driver instance` для метода по умолчанию интерфейса `Driver`;
- `after` не выполняется, когда тест прерван ошибкой; поток теста завершается ошибкой, а его сессия драйвера
  не закрывается: вызывайте `closeBrowser` или `closeApp` в `after` и проверяйте сессии серверов Selenium и
  Appium после такого запуска.

## В отчёты ничего не записывается

| Сообщение в логе | Причина и что делать |
|------------------|----------------------|
| `Failed to create reporter session for '...'` | Класс репортёра не найден или не является репортёром: проверьте значение `Main.reporterImpl` |
| `Test results will not be saved` | Для теста не создан ни один репортёр: все классы в `Main.reporterImpl` неверны |
| `Reporter session not created` | Шаг или метаданные теста были переданы репортёрам вне сессии репортёров: тест запущен без сессии или код обращается к репортёрам напрямую |
| `Failed to close reporter session for '...'` | Репортёр не смог завершить свой файл или свою транзакцию, сообщение содержит ошибку |
| `Could not find class '...'` репортёра | Значение `Main.reporterImpl` не является классом модуля: имена — `reporter.allure.AllureReporter`, `reporter.csv.CsvReporter`, `reporter.database.DatabaseReporter` |

Примечания:

- репортёр, которого нет в `Main.reporterImpl`, не создаётся вообще;
- файл CSV и файл результата Allure теста записываются, когда тест заканчивается: тест, убитый вместе с
  процессом, не оставляет файла теста;
- строки репортёра Database записываются, когда завершён шаг верхнего уровня теста.

## Мобильные устройства

| Сообщение в логе | Причина и что делать |
|------------------|----------------------|
| `No free devices. Waiting for device.` | Все устройства заняты: тест ждёт, пока устройство вернут |
| `No free devices appeared within the allotted time` | Ожидание 30 минут закончилось, тест падает с `No devices available` |
| `Device imported: '...'` / `Device returned: '...'` | Устройство взято и возвращено пулом, сообщения информационные |
| `Device added to blocklist: '...'` | Устройство не смогло дважды подряд запустить сессию: оно исключено из пула до конца запуска. Проверьте сервер Appium устройства и capabilities |
| `The 'buttonLabel' parameter is not supported on Android` | `acceptAlert` или `dismissAlert` вызван с надписью кнопки в Android: надпись игнорируется |
| `The software keyboard cannot be hidden` | Клавиатуру не удалось скрыть на устройстве, сообщение информационное |

Примечания:

- число устройств конфигурации — это предел параллельных тестов на мобильных платформах: задавайте
  `Main.threads` не больше числа устройств;
- приложение тестов берётся из capabilities устройства, см.
  [AppiumDriver](config_example.md#appiumdriver);
- экран устройства другого размера даёт другие скриншоты: держите отдельный каталог эталонных изображений для
  устройства или для размера экрана.

## Скриншоты и сравнение

| Сообщение в логе | Причина и что делать |
|------------------|----------------------|
| `Failed to encode the error screenshot of step ... as JPEG: ... The screenshot is encoded as PNG` | Формат скриншота ошибки закодировать не удалось, скриншот сохраняется как PNG |
| `Failed to encode the error screenshot of step ... as PNG: ... The step is saved without a screenshot` | Скриншот закодировать не удалось вообще, у шага нет скриншота |
| `Failed to take a screenshot of the error: ...` | Скриншот ошибки снять не удалось, обычно потому что сессия уже не открыта |
| `Value ... of the parameter errorScreenshotQuality is out of range` | Качество ограничено диапазоном 10-100 |

Примечания:

- скриншот ошибки неуспешного шага делается, когда включён `Screenshot.takeScreenshotOnError`;
- изображения сравнения всегда PNG, настройки скриншотов ошибок их не меняют.

## Логи

- консольный лог управляется параметром `Main.consoleLogLevel`: `DEBUG`, `INFO`, `WARN` или `ERROR`;
- строки шагов пишутся всегда, уровень меняет только строки фреймворка;
- идентификатор потока в начале строки показывает, какой тест написал сообщение: тесты выполняются параллельно;
- `Program arguments:` в начале запуска — это список аргументов запуска;
- `Tests to run: <X> (total: <T>, filtered out: <Y>, disabled: <Z>)` — это сводка сьюта: стартуют `X`
  тестов, `T` — число тестов после аргумента `-tests`, `Y` — число тестов, отсеянных фильтрами по
  метаданным, `Z` — число тестов с `@DisabledTest`, поэтому `X + Y + Z = T`; имя теста в аргументе `-tests`,
  не совпавшее ни с одним тестом списка, пропускается, поэтому число может быть меньше ожидаемого;
- `Disabled tests (<Z>):` и строки `- <id>: <reason>` перечисляют тесты с `@DisabledTest` и их причины: эти
  тесты не создаются и не запускаются.
