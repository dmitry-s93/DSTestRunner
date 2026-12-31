[English](../en/actions.md) | **Русский**

# Доступные действия

Действие — это функция, которая выполняет одну операцию в браузере или на мобильном устройстве и
возвращает результат `ActionData`. Действия вызываются внутри шагов теста:

```kotlin
step("01", click(loginPage.loginButton))
step("02", checkLoadPage(inventoryPage) {
    takeScreenshot {
        ignoreElement(inventoryPage.burgerMenuButton)
    }
})
```

Имя действия, его параметры и результат записываются в шаги отчёта, поэтому каждый шаг показывает, что
было сделано, с какими аргументами и с каким статусом.

## Contents (Содержание)

- [Как читать эту страницу](#как-читать-эту-страницу)
- [Написание шагов](#написание-шагов)
- [Локаторы](#локаторы)
- [Сессии и приложения](#сессии-и-приложения)
- [Навигация и страницы](#навигация-и-страницы)
- [Действия над элементами](#действия-над-элементами)
- [Проверки элементов](#проверки-элементов)
- [Данные, хранилище и SQL](#данные-хранилище-и-sql)
- [JavaScript](#javascript)
- [Устройство, местоположение и сеть](#устройство-местоположение-и-сеть)
- [Оповещения](#оповещения)
- [Служебные действия](#служебные-действия)
- [Параметры действий](#параметры-действий)
- [Ограничения и примечания](#ограничения-и-примечания)
- [Устаревшие перегрузки](#устаревшие-перегрузки)
- [Подробные страницы действий](#подробные-страницы-действий)

## Как читать эту страницу

Действия сгруппированы по назначению. Столбцы таблиц означают следующее:

- **Web** — действие реализовано драйвером `driver.web.WebDriver`;
- **Android** — действие реализовано драйвером `driver.mobile.AndroidAppiumDriver`;
- **iOS** — действие реализовано драйвером `driver.mobile.IOSAppiumDriver`.

Значение отметок:

| Отметка | Значение |
|---------|----------|
| ✅ | Действие поддерживается на этой платформе |
| ❌ | Действие не применимо к этой платформе: драйвер его не реализует, последствие описано в разделе [Ограничения и примечания](#ограничения-и-примечания) |
| ⚠️ | Действие поддерживается, но с ограничением, см. [Ограничения и примечания](#ограничения-и-примечания) |

Каждое имя действия в таблицах — это ссылка на страницу с сигнатурой, параметрами и примерами
использования: [Подробные страницы действий](#подробные-страницы-действий). Параметры всех действий также
собраны в одной таблице: [Параметры действий](#параметры-действий).

Каждое действие — это функция в одном из трёх пакетов модуля `core`:

| Пакет | Действия |
|-------|----------|
| `action.actions` | Действия, работающие на всех платформах: `click`, `setFieldValue`, `checkLoadPage`, `waitTime` и другие |
| `action.actions.web` | Действия веб-браузеров: `openBrowser`, `setPage`, `switchToWindow`, `executeJavaScript` и другие |
| `action.actions.mobile` | Действия мобильных приложений: `openApp`, `swipeElement`, `setLocation`, `acceptAlert` и другие |

## Написание шагов

Действие вызывается с `Element`, `Page` или простыми значениями в качестве аргументов. Большинство действий
также принимают необязательный блок параметров:

```kotlin
step("01", setFieldValue(loginPage.usernameEdit, standardUser.login))
step("02", setFieldValue(loginPage.usernameEdit, standardUser.login) {
    sequenceMode()
    hideKeyboard = false
})
```

Правила, действующие для всех действий:

- вызов `step("<step_id>", <action>)` выполняет действие немедленно и передаёт его результат репортёрам;
  неуспешный обязательный шаг останавливает тест, опциональный шаг (`optional = true`) — нет;
- действие возвращает `PASSED`, когда операция выполнена, `FAILED`, когда проверка не прошла (элемент
  отсутствует, значение не совпадает), и `BROKEN`, когда саму операцию выполнить не удалось (исключение в
  драйвере, пустой локатор, тип локатора, не поддерживаемый драйвером);
- операция, которую драйвер не реализует вообще, выбрасывает `NotImplementedError`, а это `Error`, а не
  `Exception`: такой вызов не преобразуется в `BROKEN`, он прерывает тест, см.
  [Ограничения и примечания](#ограничения-и-примечания);
- если включён `Screenshot.takeScreenshotOnError`, действие со статусом `FAILED` или `BROKEN` прикрепляет
  скриншот ошибки, его формат задаёт `Screenshot.errorScreenshotFormat`;
- значение `Element.displayName` используется в имени шага по умолчанию;
- плейсхолдер из хранилища теста, например `{Login}`, заменяется в значениях параметров действия
  (`setFieldValue`, `checkElementValue`, `setSelectValue`, `executeSql`, `executeJavaScript`, `setPage`,
  `uploadFile`, `locatorArgument`) и **не** заменяется в строке локатора `Element`; чтобы подставить
  сохранённое значение в локатор, передайте его через `locatorArgument("{Login}")`;
- локатор элемента форматируется через `String.format` перед поиском, поэтому знак процента в локаторе
  нужно удваивать: `//div[contains(.,'50%%')]`;
- `Page`, переданная в `openBrowser`, `setPage` или `checkLoadPage`, становится текущей страницей теста и
  определяет имена элементов, доступные для устаревших вызовов по строке; `switchToWindow` и `closeWindow`
  используют только URL страницы и не меняют текущую страницу.

## Локаторы

Элемент описывается как `test.page.Element(Locator(...), displayName = "...")`. Тип локатора задаётся через
`test.element.LocatorType`; когда тип не указан, используется XPath.

| Тип локатора | Web | Android | iOS |
|--------------|:---:|:-------:|:---:|
| `LocatorType.XPATH` (он же по умолчанию) | ✅ | ✅ | ✅ |
| `LocatorType.CSS_SELECTOR` | ✅ | ❌ | ❌ |
| `LocatorType.CLASS_NAME` | ✅ | ✅ | ✅ |
| `LocatorType.ID` | ✅ | ✅ | ✅ |
| `LocatorType.ACCESSIBILITY_ID` | ❌ | ✅ | ✅ |
| `LocatorType.ANDROID_UI_AUTOMATOR` | ❌ | ✅ | ❌ |
| `LocatorType.ANDROID_CLASS_CHAIN` | ❌ | ✅ | ❌ |
| `LocatorType.ANDROID_PREDICATE_STRING` | ❌ | ✅ | ❌ |
| `LocatorType.IOS_CLASS_CHAIN` | ❌ | ❌ | ✅ |
| `LocatorType.IOS_PREDICATE_STRING` | ❌ | ❌ | ✅ |

Тип локатора, не поддерживаемый активным драйвером, выбрасывает `UnsupportedOperationException` внутри
действия, поэтому шаг становится `BROKEN`.

Что является значением локатора по типам:

| Тип | Значение локатора |
|-----|-------------------|
| `XPATH` | Выражение XPath, например `//button[@id='login']` |
| `CSS_SELECTOR` | CSS-селектор, например `#login-form input[name='login']` |
| `CLASS_NAME` | Имя CSS-класса в вебе, имя класса Android или `XCUIElementType` в iOS, например `android.widget.TextView` |
| `ID` | Атрибут `id` в вебе, `resource-id` в Android, `name` элемента в iOS, например `com.example.app:id/login` |
| `ACCESSIBILITY_ID` | Идентификатор доступности элемента |
| `ANDROID_UI_AUTOMATOR` | Выражение Android UI Automator, например `new UiSelector().text("Login")` |
| `ANDROID_CLASS_CHAIN` | Выражение Android class chain, например ``**/android.widget.TextView[`text == "Login"`]`` |
| `ANDROID_PREDICATE_STRING` | Predicate string Android, например `text == "Login"` |
| `IOS_CLASS_CHAIN` | Выражение iOS class chain, например ``**/XCUIElementTypeButton[`label == "Login"`]`` |
| `IOS_PREDICATE_STRING` | Predicate string iOS, например `type == 'XCUIElementTypeButton' AND label == 'Login'` |

Примеры элементов с разными типами локаторов есть в файле
[writing_tests.md](writing_tests.md#локаторы).

`Locator(value, type, ignoreVisibility = true)` позволяет находить элемент, даже когда он не отображается:
для такого локатора веб-драйвер и драйвер iOS пропускают проверку видимости; драйвер Android игнорирует
флаг, потому что его поиск не проверяет видимость элементов.

`Element` может также нести параметры, используемые действием `checkInputField`: `maxSize`, `allowedChars`
и `pattern`. `Element` с плейсхолдером `%s` в локаторе используется вместе с параметром действия
`locatorArgument(...)`:

```kotlin
val fieldByName = Element(Locator("//*[@text='%s']"), displayName = "Field by name")

step("01", click(fieldByName) {
    locatorArgument("{FieldName}")
})
```

## Сессии и приложения

| Действие | Описание | Web | Android | iOS |
|----------|----------|:---:|:-------:|:---:|
| [openBrowser](actions/open_browser.md) | Запускает сессию драйвера и открывает браузер на указанной странице | ✅ | ❌ | ❌ |
| [closeBrowser](actions/close_browser.md) | Закрывает браузер и завершает сессию драйвера | ✅ | ❌ | ❌ |
| [openApp](actions/open_app.md) | Запускает сессию драйвера и открывает мобильное приложение | ❌ | ✅ | ✅ |
| [closeApp](actions/close_app.md) | Закрывает мобильное приложение и завершает сессию драйвера | ❌ | ✅ | ✅ |
| [installApp](actions/install_app.md) | Устанавливает приложение | ❌ | ✅ | ✅ |
| [activateApp](actions/activate_app.md) | Активирует приложение | ❌ | ✅ | ✅ |
| [terminateApp](actions/terminate_app.md) | Завершает работу приложения | ❌ | ✅ | ✅ |
| [removeApp](actions/remove_app.md) | Удаляет приложение | ❌ | ✅ | ✅ |
| [isAppInstalled](actions/is_app_installed.md) | Проверяет, установлено ли приложение | ❌ | ✅ | ✅ |

Примечания:

- драйвер сессии создаётся по параметру `Main.driverImpl` конфигурации; открытая сессия, обнаруженная при
  вызове `openBrowser` или `openApp`, сначала закрывается;
- `openBrowser` открывает переданную ему страницу, поэтому обычно это первый шаг блока `before`;
- `closeBrowser` и `closeApp` завершают сессию драйвера: браузер закрывается, а устройство возвращается в
  пул `DeviceFactory`; сессия, не закрытая этими действиями, остаётся открытой до тех пор, пока тот же поток
  не начнёт следующий тест, поэтому `closeBrowser` и `closeApp` относятся к блоку `after`;
- `installApp` устанавливает приложение из capability `appium:app`, когда `appPath` не передан;
  `activateApp`, `terminateApp`, `removeApp` и `isAppInstalled` используют capability `appium:appPackage` в
  Android и `appium:bundleId` в iOS, когда `bundleId` не передан.

## Навигация и страницы

| Действие | Описание | Web | Android | iOS |
|----------|----------|:---:|:-------:|:---:|
| [setPage](actions/set_page.md) | Переходит на указанную страницу и делает её текущей страницей | ✅ | ❌ | ❌ |
| [checkLoadPage](actions/check_load_page.md) | Проверяет, что указанная страница загрузилась: URL (веб), идентификатор страницы и прелоадер | ✅ | ✅ | ✅ |
| [navigateBack](actions/navigate_back.md) | Возвращается назад | ✅ | ✅ | ❌ |
| [switchToWindow](actions/switch_to_window.md) | Переключается на первое другое окно или на окно с указанной страницей | ✅ | ❌ | ❌ |
| [closeWindow](actions/close_window.md) | Закрывает активное окно или окно с указанной страницей | ✅ | ❌ | ❌ |
| [getUrlValue](actions/get_url_value.md) | Получает текущий URL браузера и сохраняет его в хранилище теста | ✅ | ❌ | ❌ |

Примечания:

- `checkLoadPage` ждёт до `WebDriver.pageLoadTimeout` (веб) или `AppiumDriver.pageLoadTimeout` (мобильные),
  пока идентификатор страницы не будет найден, а элементы блока `PreloaderElements` не перестанут
  отображаться; в вебе URL текущей страницы также должен начинаться с URL страницы; в мобильных платформах
  поиск идентификатора начинает прокручивать экран, если страница не загружается за несколько секунд;
- `checkLoadPage` — это действие, которое делает скриншоты страницы: `takeScreenshot { }` внутри шага
  сохраняет скриншот и сравнивает его с эталонным изображением, см. [Скриншоты](../../README.ru.md#скриншоты);
- `skipPreloaderCheck()` внутри `checkLoadPage` игнорирует элементы прелоадера для этого шага;
- `navigateBack` не реализовано в драйвере iOS, см.
  [Ограничения и примечания](#ограничения-и-примечания).

## Действия над элементами

| Действие | Описание | Web | Android | iOS |
|----------|----------|:---:|:-------:|:---:|
| [click](actions/click.md) | Нажимает на элемент | ✅ | ✅ | ✅ |
| [setFieldValue](actions/set_field_value.md) | Вводит значение в поле ввода | ✅ | ✅ | ⚠️ |
| [setSelectValue](actions/set_select_value.md) | Выбирает значение по видимому тексту из выпадающего списка | ✅ | ❌ | ❌ |
| [uploadFile](actions/upload_file.md) | Загружает файл в поле загрузки файла | ✅ | ❌ | ❌ |
| [hoverOverElement](actions/hover_over_element.md) | Наводит курсор на элемент | ✅ | ❌ | ❌ |
| [swipeElement](actions/swipe_element.md) | Делает свайп по элементу в указанном направлении | ❌ | ✅ | ✅ |
| [performTouchAction](actions/perform_touch_action.md) | Выполняет последовательность сенсорных действий над элементом | ✅ | ✅ | ✅ |

Примечания:

- `setFieldValue` сначала очищает поле, затем вводит значение; `sequenceMode()` вводит значение посимвольно
  с задержкой, `hideKeyboard = false` оставляет клавиатуру открытой на мобильных устройствах; драйвер iOS
  игнорирует `sequenceMode()`;
- `hoverOverElement` реализовано только веб-драйвером;
- `swipeElement` использует перечисление `Direction`: `Direction.UP`, `Direction.DOWN`, `Direction.LEFT`,
  `Direction.RIGHT`;
- `performTouchAction` строит последовательность указателя на элементе через `pointer()` и `addAction(...)`:
  `pause(millis)`, `down()`, `up()`, `move(x, y, millis)`, `click(x, y)`,
  `clickAndMove(startX, startY, endX, endY, millis)`, `longPress(x, y, millis)`. Координаты задаются
  относительно центра элемента; в iOS они делятся на масштаб экрана устройства.

## Проверки элементов

| Действие | Описание | Web | Android | iOS |
|----------|----------|:---:|:-------:|:---:|
| [isExist](actions/is_exist.md) | Проверяет наличие элемента, шаг падает, если элемент не найден | ✅ | ✅ | ✅ |
| [isNotExist](actions/is_not_exist.md) | Проверяет отсутствие элемента, шаг проходит, если элемент не найден | ✅ | ✅ | ✅ |
| [isEnabled](actions/is_enabled.md) | Проверяет, что элемент включён | ✅ | ✅ | ✅ |
| [isDisabled](actions/is_disabled.md) | Проверяет, что элемент отключён | ✅ | ✅ | ✅ |
| [checkElementValue](actions/check_element_value.md) | Проверяет, что значение элемента совпадает с ожидаемым значением | ✅ | ✅ | ✅ |
| [checkInputField](actions/check_input_field.md) | Проверяет поле ввода: максимальную длину, разрешённые символы и шаблон | ✅ | ✅ | ✅ |

Примечания:

- `isExist` и `isNotExist` ждут до `elementTimeout` (или `waitAtMostMillis`), пока элемент не появится или
  не исчезнет; поиск прокруткой включён по умолчанию в вебе и Android и выключен по умолчанию в iOS,
  параметр `scrollToFindElement` это переопределяет;
- `checkElementValue` сравнивает текст элемента; `waitForExpectedValue()` ждёт до `elementTimeout`
  ожидаемого значения, `regexMode()` сравнивает значение с регулярным выражением;
- `checkInputField` генерирует значения генератором регулярных выражений: он проверяет, что значение длиннее
  `maxSize` обрезается до `maxSize`, что поле принимает все разрешённые символы (`allowedChars`) и
  отклоняет остальные, и что значение соответствует `pattern`; значения берутся из параметров действия или из
  `Element` (`maxSize`, `allowedChars`, `pattern`); `doNotCheckAllowedChars()` пропускает проверку
  разрешённых символов, поле без `allowedChars` проверяется с любыми символами;
- действие `checkInputField` изменяет содержимое поля, поэтому обычно его вызывают до остальных проверок
  того же поля.

## Данные, хранилище и SQL

| Действие | Описание | Web | Android | iOS |
|----------|----------|:---:|:-------:|:---:|
| [importUser](actions/import_user.md) | Импортирует пользователя из блока `UserList` в хранилище теста | ✅ | ✅ | ✅ |
| [setValueToStorage](actions/set_value_to_storage.md) | Сохраняет значение или значение элемента в хранилище теста | ✅ | ✅ | ✅ |
| [executeSql](actions/execute_sql.md) | Выполняет SQL-запрос к базе данных из блока `DatabaseList` | ✅ | ✅ | ✅ |

Примечания:

- хранилище теста — это набор пар `name -> value` текущего теста; значения сохраняются через
  `setValueToStorage`, `importUser`, `executeSql` и `getUrlValue` и доступны в следующих шагах как
  плейсхолдеры `{name}`;
- `setValueToStorage` требует значение или элемент: `setValueToStorage("Name", "value")` сохраняет значение,
  `setValueToStorage("Name", element)` сохраняет текст элемента, `attributeName` сохраняет значение атрибута
  вместо текста;
- `executeSql` с `resultAlias` сохраняет первый столбец первой строки результата запроса; SQL-запрос можно
  задать параметром `sql` или параметром `sqlFile`, файл с запросом читается из каталога `sql/` ресурсов;
- `executeSql` открывает новое соединение для каждого вызова, используя `url`, `username` и `password` базы
  данных из блока `DatabaseList` конфигурации; база данных, имени которой нет в блоке, приводит шаг к
  неуспеху.

## JavaScript

| Действие | Описание | Web | Android | iOS |
|----------|----------|:---:|:-------:|:---:|
| [executeJavaScript](actions/execute_javascript.md) | Выполняет скрипт JavaScript на текущей странице | ✅ | ❌ | ❌ |

Примечания:

- скрипт задаётся параметром `script` или параметром `jsFile`, файл со скриптом читается из каталога `js/`
  ресурсов;
- параметры файлового скрипта заменяются через `jsFileParameter("name", "value")`, скрипт без файла
  обрабатывается плейсхолдерами хранилища теста; результат скрипта в тест не возвращается.

## Устройство, местоположение и сеть

| Действие | Описание | Web | Android | iOS |
|----------|----------|:---:|:-------:|:---:|
| [setLocation](actions/set_location.md) | Задаёт местоположение устройства | ❌ | ✅ | ✅ |
| [checkLocation](actions/check_location.md) | Проверяет текущее местоположение устройства | ❌ | ✅ | ✅ |
| [disableDataConnection](actions/disable_data_connection.md) | Отключает передачу данных мобильной сети | ❌ | ✅ | ❌ |
| [enableDataConnection](actions/enable_data_connection.md) | Включает передачу данных мобильной сети | ❌ | ✅ | ❌ |
| [setNetworkSpeed](actions/set_network_speed.md) | Задаёт режим пропускной способности сети устройства | ❌ | ✅ | ❌ |

Примечания:

- `setLocation` и `checkLocation` принимают широту и долготу в десятичных градусах;
- `checkLocation` ждёт до 10 секунд, пока расстояние между текущим и ожидаемым местоположением не станет не
  больше `maxDistanceInMeters` (10 метров по умолчанию); расстояние вычисляется по формуле гаверсинуса;
- `disableDataConnection`, `enableDataConnection` и `setNetworkSpeed` реализованы только драйвером Android.

## Оповещения

| Действие | Описание | Web | Android | iOS |
|----------|----------|:---:|:-------:|:---:|
| [checkAlertText](actions/check_alert_text.md) | Проверяет текст оповещения | ❌ | ✅ | ✅ |
| [acceptAlert](actions/accept_alert.md) | Принимает оповещение | ❌ | ⚠️ | ✅ |
| [dismissAlert](actions/dismiss_alert.md) | Отклоняет оповещение | ❌ | ⚠️ | ✅ |

Примечания:

- `checkAlertText` проверяет, что текст оповещения содержит указанный текст, параметр `fullMatch` требует
  равенства указанному тексту;
- `acceptAlert` и `dismissAlert` принимают параметр `buttonLabel`, чтобы нажать кнопку с указанной
  надписью; параметр поддерживается только в iOS, в Android он игнорируется с предупреждением в логе;
- оповещение ожидается до `pageLoadTimeout`; не появившееся оповещение делает шаг `BROKEN` с ошибкой
  драйвера.

## Служебные действия

| Действие | Описание | Web | Android | iOS |
|----------|----------|:---:|:-------:|:---:|
| [waitTime](actions/wait_time.md) | Ожидает указанное время в миллисекундах | ✅ | ✅ | ✅ |

## Параметры действий

В таблице перечислены параметры блоков действий, переменные действий и функции, которые меняют поведение
действия. Параметр, который не задан, сохраняет значение по умолчанию.

| Действие | Параметр | По умолчанию | Описание |
|----------|----------|--------------|----------|
| `click`, `checkElementValue`, `checkInputField`, `setFieldValue`, `setSelectValue`, `uploadFile`, `hoverOverElement`, `isEnabled`, `isDisabled`, `isExist`, `isNotExist`, `swipeElement`, `performTouchAction`, `setValueToStorage` | `locatorArgument(value)` | — | Подставляет значение в очередной плейсхолдер `%s` локатора в том порядке, в котором переданы аргументы; значение обрабатывается плейсхолдерами хранилища теста |
| `click`, `checkElementValue`, `isExist`, `isNotExist` | `scrollToFindElement` | `true` | Определяет, ищется ли элемент прокруткой страницы или экрана |
| `isExist`, `isNotExist` | `scrollToFindElement` (iOS) | `false` | В iOS экран не прокручивается, если не задано `scrollToFindElement = true` |
| `isExist`, `isNotExist` | `waitAtMostMillis` | `elementTimeout` | Время ожидания элемента; `0` выполняет одну проверку без ожидания |
| `setFieldValue` | `sequenceMode()` | выкл. | Вводит значение посимвольно с задержкой; игнорируется в iOS |
| `setFieldValue` | `hideKeyboard` | `true` | Скрывает клавиатуру после ввода значения на мобильных устройствах |
| `checkElementValue` | `waitForExpectedValue()` | выкл. | Ждёт до `elementTimeout` ожидаемого значения |
| `checkElementValue` | `regexMode()` | выкл. | Сравнивает значение с ожидаемым как регулярное выражение |
| `checkInputField` | `maxSize` | `Element.maxSize` | Максимальная длина поля |
| `checkInputField` | `allowedChars` | `Element.allowedChars` | Символы, разрешённые в поле, тело класса символов регулярного выражения |
| `checkInputField` | `pattern` | `Element.pattern` | Шаблон, которому должно соответствовать значение поля |
| `checkInputField` | `doNotCheckAllowedChars()` | выкл. | Пропускает проверку разрешённых символов |
| `checkLoadPage` | `skipPreloaderCheck()` | выкл. | Игнорирует элементы прелоадера при проверке страницы |
| `checkLoadPage` | `takeScreenshot { }` | скриншот не делается | Делает скриншот страницы и сравнивает его с эталонным изображением |
| `checkLoadPage` | `longScreenshot` (в `takeScreenshot`) | `true` | Делает скриншот всей страницы или всего экрана вместо видимой области |
| `checkLoadPage` | `elementScreenshot(element, vararg locatorArguments)` (в `takeScreenshot`) | — | Делает скриншот указанного элемента |
| `checkLoadPage` | `ignoreElement(element, vararg locatorArguments)` / `ignoreElement(rectangle)` (в `takeScreenshot`) | — | Делает указанный элемент или прямоугольник игнорируемым при сравнении |
| `executeSql` | `sql` | — | Текст SQL-запроса |
| `executeSql` | `sqlFile` | — | Имя файла с SQL-запросом в каталоге `sql/` ресурсов |
| `executeSql` | `sqlFileParameter(param, value)` | — | Подставляет значение в плейсхолдер `{param}` файла SQL |
| `executeSql` | `resultAlias` | — | Имя переменной хранилища теста для результата запроса |
| `executeJavaScript` | `script` | — | Текст скрипта JavaScript |
| `executeJavaScript` | `jsFile` | — | Имя файла со скриптом в каталоге `js/` ресурсов |
| `executeJavaScript` | `jsFileParameter(param, value)` | — | Подставляет значение в плейсхолдер `{param}` файла скрипта |
| `setPage` | `pageUrl` | URL страницы из `PageData` | URL для открытия вместо URL страницы |
| `setPage` | `addUrlParameter(param, value)` | — | Добавляет параметр запроса к URL страницы |
| `setPage` | `setUrlArgument(arg, value)` | — | Подставляет значение в аргумент `{arg}` URL страницы |
| `getUrlValue` | `pattern` | — | Регулярное выражение, применяемое к URL; сохраняется первая группа, когда в выражении есть группы, иначе всё совпадение |
| `checkAlertText` | `fullMatch` | `false` | Требует, чтобы текст оповещения был равен указанному тексту, а не содержал его |
| `checkLocation` | `maxDistanceInMeters` | `10.0` | Допустимое расстояние между текущим и ожидаемым местоположением в метрах |
| `installApp` | `appPath` | capability `appium:app` | Путь к приложению для установки |
| `activateApp`, `terminateApp`, `removeApp`, `isAppInstalled` | `bundleId` | `appium:appPackage` (Android) или `appium:bundleId` (iOS) | Идентификатор приложения |
| `acceptAlert`, `dismissAlert` | `buttonLabel` | — | Надпись кнопки, которую нужно нажать, только iOS |

### Параметры шага

Действие сообщает параметры своего шага. Значения сохраняют свои типы и преобразуются в строки отчёта в
одном месте, перед записью шага в отчёт: строка записывается как есть, число и boolean — через `toString`,
константа перечисления — по имени, коллекция — как JSON-массив, а структура — как JSON-объект. Значение
`null` и пустая коллекция не записываются вовсе, поэтому в отчёте нет ключа с пустым значением.

| Ключ | Тип значения | Действия | Описание |
|------|--------------|----------|----------|
| `elementName` | строка | действия над элементами, `setValueToStorage` | Отображаемое имя элемента; `setValueToStorage` пишет его только тогда, когда задан элемент |
| `elementLocator` | строка | действия над элементами, `setValueToStorage` | Локатор элемента с подставленными аргументами локатора; `setValueToStorage` пишет его только тогда, когда задан элемент и локатор разрешён |
| `elementValue` | строка | `checkElementValue` | Прочитанное значение элемента |
| `expectedValue` | строка | `checkElementValue` | Ожидаемое значение; пишется, когда оно отличается от значения элемента |
| `waitForExpectedValue` | boolean | `checkElementValue` | Пишется всегда, в том числе `false` |
| `regexMode` | boolean | `checkElementValue` | Пишется только когда режим включён |
| `maxSize` | число | `checkInputField` | Максимальная длина поля |
| `pattern` | строка | `checkInputField` | Шаблон значения поля |
| `allowedCharsPattern` | строка | `checkInputField` | Символы, разрешённые в поле; пишется, когда не используется класс по умолчанию `.` |
| `doNotCheckAllowedChars` | boolean | `checkInputField` | Пишется только когда проверка выключена |
| `waitAtMostMillis` | число | `isExist`, `isNotExist` | Время ожидания элемента |
| `value` | строка | `setFieldValue`, `setSelectValue`, `setValueToStorage` | Значение, которое вводится или сохраняется |
| `sequenceMode` | boolean | `setFieldValue` | Пишется всегда, в том числе `false` |
| `file` | строка | `uploadFile` | Путь к загружаемому файлу |
| `direction` | имя перечисления | `swipeElement` | `UP`, `DOWN`, `LEFT` или `RIGHT` |
| `name` | строка | `setValueToStorage` | Имя переменной хранилища теста |
| `attributeName` | строка | `setValueToStorage` | Имя атрибута элемента |
| `millis` | число | `waitTime` | Время ожидания в миллисекундах |
| `pageName` | строка | `checkLoadPage`, `openBrowser`, `setPage`, `closeWindow`, `switchToWindow` | Имя страницы |
| `pageUrl` | строка | те же действия | URL страницы |
| `pageIdentifier` | строка | `checkLoadPage` | Локатор идентификатора страницы; не пишется, когда у страницы нет идентификатора |
| `ignoredElements` | JSON-массив строк | `checkLoadPage` | Локаторы элементов, игнорируемых на скриншоте |
| `ignoredRectangles` | JSON-массив объектов | `checkLoadPage` | Прямоугольники, игнорируемые на скриншоте, каждый с полями `x`, `y`, `width` и `height` |
| `screenshotAreas` | JSON-массив строк | `checkLoadPage` | Локаторы областей скриншота |
| `database` | строка | `executeSql` | Имя базы данных из конфигурации |
| `sql` | строка | `executeSql` | Выполненный SQL-запрос |
| `result` | строка | `executeSql` | Результат запроса |
| `updateCount` | число | `executeSql` | Число строк, изменённых запросом; не пишется для `-1` |
| `script` | строка | `executeJavaScript` | Выполненный скрипт JavaScript |
| `url` | строка | `getUrlValue` | Текущий URL браузера |
| `alias` | строка | `getUrlValue` | Имя переменной хранилища теста |
| `latitude`, `longitude` | число | `setLocation` | Задаваемое местоположение |
| `expectedLatitude`, `expectedLongitude` | число | `checkLocation` | Ожидаемое местоположение |
| `currentLatitude`, `currentLongitude` | число | `checkLocation` | Местоположение устройства |
| `distanceBetweenPoints` | число | `checkLocation` | Расстояние между текущим и ожидаемым местоположением в метрах |
| `maxDistanceInMeters` | число | `checkLocation` | Допустимое расстояние в метрах |
| `text` | строка | `checkAlertText` | Ожидаемый текст оповещения |
| `alertText` | строка | `checkAlertText` | Прочитанный текст оповещения |
| `buttonLabel` | строка | `acceptAlert`, `dismissAlert` | Надпись кнопки, которую нужно нажать |
| `appPath` | строка | `installApp` | Путь к приложению |
| `bundleId` | строка | `activateApp`, `terminateApp`, `removeApp`, `isAppInstalled` | Идентификатор приложения |
| `networkSpeed` | имя перечисления | `setNetworkSpeed` | Константа `NetworkSpeed` |
| `user` | строка | `importUser` | Имя пользователя из конфигурации |

`importUser` также записывает каждое поле пользователя под именем поля с префиксом действия,
`"${prefix}_${fieldName}"`, а `executeSql` и `executeJavaScript` записывают параметры файла под ключами,
которые пользователь задаёт в `sqlFileParameter` и `jsFileParameter`. Ключи, заданные пользователем, не
переименовываются.

## Ограничения и примечания

- вызов действия, которое активный драйвер не реализует, завершает тест с `NotImplementedError`: ошибку
  печатает поток теста, а остальные тесты запуска продолжают выполняться. Такими действиями являются
  `setSelectValue` и `navigateBack` в iOS, `setSelectValue` в Android, веб-действия
  `executeJavaScript`, `hoverOverElement`, `uploadFile`, `switchToWindow`, `closeWindow`, `setPage` и
  `getUrlValue` в мобильных драйверах, мобильные действия `swipeElement`, `setLocation`, `checkLocation`,
  `checkAlertText`, `acceptAlert`, `dismissAlert`, `installApp`, `activateApp`, `terminateApp`, `removeApp`
  и `isAppInstalled` в веб-драйвере, а также `disableDataConnection`, `enableDataConnection` и
  `setNetworkSpeed` в iOS;
- тип локатора, который активный драйвер не поддерживает, например `CSS_SELECTOR` в Android, выбрасывает
  `UnsupportedOperationException` внутри действия, поэтому такой шаг становится `BROKEN`;
- поиск элемента в Android и iOS прокручивает экран к элементу, когда поиск прокруткой включён; это может
  изменить положение экрана;
- действия `isExist` и `isNotExist` по умолчанию ждут элемент до `elementTimeout`, поэтому негативная
  проверка отсутствующего элемента занимает весь таймаут, если не задано `waitAtMostMillis = 0`;
- вызовы по строке, например `click("LoginButton")`, устарели, см.
  [Устаревшие перегрузки](#устаревшие-перегрузки).

## Устаревшие перегрузки

Действия, принимающие элемент, можно также вызвать с именем элемента текущей страницы. Такие перегрузки
помечены `@Deprecated` и сохранены для совместимости; вызовы с `Element` рекомендуются:

```kotlin
step("01", click("LoginButton"))          // устарело
step("01", click(loginPage.loginButton))  // рекомендуется
```

Устаревшие перегрузки:

| Устаревший вызов | Замена |
|------------------|--------|
| `click(elementName)`, `setFieldValue(elementName, value)`, `setSelectValue(elementName, value)`, `uploadFile(elementName, filePath)`, `hoverOverElement(elementName)`, `swipeElement(elementName, direction)`, `performTouchAction(elementName)`, `isExist(elementName)`, `isNotExist(elementName)`, `isEnabled(elementName)`, `isDisabled(elementName)`, `checkElementValue(elementName, expectedValue)`, `checkInputField(elementName)` | То же действие с объектом `Element` |
| `openBrowser(pageData)`, `setPage(pageData)`, `switchToWindow(pageData)`, `checkLoadPage(pageData)` | То же действие с объектом `Page` |
| `elementScreenshot(elementName, vararg locatorArguments)`, `ignoreElement(elementName, vararg locatorArguments)` в `takeScreenshot` | Те же функции с объектом `Element` |

## Подробные страницы действий

У каждого действия есть страница с описанием параметров и примерами использования:

| Действие | Страница |
|----------|----------|
| `openBrowser` | [actions/open_browser.md](actions/open_browser.md) |
| `closeBrowser` | [actions/close_browser.md](actions/close_browser.md) |
| `openApp` | [actions/open_app.md](actions/open_app.md) |
| `closeApp` | [actions/close_app.md](actions/close_app.md) |
| `installApp` | [actions/install_app.md](actions/install_app.md) |
| `activateApp` | [actions/activate_app.md](actions/activate_app.md) |
| `terminateApp` | [actions/terminate_app.md](actions/terminate_app.md) |
| `removeApp` | [actions/remove_app.md](actions/remove_app.md) |
| `isAppInstalled` | [actions/is_app_installed.md](actions/is_app_installed.md) |
| `setPage` | [actions/set_page.md](actions/set_page.md) |
| `checkLoadPage` | [actions/check_load_page.md](actions/check_load_page.md) |
| `navigateBack` | [actions/navigate_back.md](actions/navigate_back.md) |
| `switchToWindow` | [actions/switch_to_window.md](actions/switch_to_window.md) |
| `closeWindow` | [actions/close_window.md](actions/close_window.md) |
| `getUrlValue` | [actions/get_url_value.md](actions/get_url_value.md) |
| `click` | [actions/click.md](actions/click.md) |
| `setFieldValue` | [actions/set_field_value.md](actions/set_field_value.md) |
| `setSelectValue` | [actions/set_select_value.md](actions/set_select_value.md) |
| `uploadFile` | [actions/upload_file.md](actions/upload_file.md) |
| `hoverOverElement` | [actions/hover_over_element.md](actions/hover_over_element.md) |
| `swipeElement` | [actions/swipe_element.md](actions/swipe_element.md) |
| `performTouchAction` | [actions/perform_touch_action.md](actions/perform_touch_action.md) |
| `isExist` | [actions/is_exist.md](actions/is_exist.md) |
| `isNotExist` | [actions/is_not_exist.md](actions/is_not_exist.md) |
| `isEnabled` | [actions/is_enabled.md](actions/is_enabled.md) |
| `isDisabled` | [actions/is_disabled.md](actions/is_disabled.md) |
| `checkElementValue` | [actions/check_element_value.md](actions/check_element_value.md) |
| `checkInputField` | [actions/check_input_field.md](actions/check_input_field.md) |
| `importUser` | [actions/import_user.md](actions/import_user.md) |
| `setValueToStorage` | [actions/set_value_to_storage.md](actions/set_value_to_storage.md) |
| `executeSql` | [actions/execute_sql.md](actions/execute_sql.md) |
| `executeJavaScript` | [actions/execute_javascript.md](actions/execute_javascript.md) |
| `setLocation` | [actions/set_location.md](actions/set_location.md) |
| `checkLocation` | [actions/check_location.md](actions/check_location.md) |
| `disableDataConnection` | [actions/disable_data_connection.md](actions/disable_data_connection.md) |
| `enableDataConnection` | [actions/enable_data_connection.md](actions/enable_data_connection.md) |
| `setNetworkSpeed` | [actions/set_network_speed.md](actions/set_network_speed.md) |
| `checkAlertText` | [actions/check_alert_text.md](actions/check_alert_text.md) |
| `acceptAlert` | [actions/accept_alert.md](actions/accept_alert.md) |
| `dismissAlert` | [actions/dismiss_alert.md](actions/dismiss_alert.md) |
| `waitTime` | [actions/wait_time.md](actions/wait_time.md) |
