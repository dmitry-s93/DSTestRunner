[English](../en/config_example.md) | **Русский**

# Конфигурация

Раннер настраивается файлом JSON, который читается из classpath (ресурсов модуля с тестами). Каждый блок
файла необязателен, но блок, обязательный для выбранного драйвера, должен присутствовать: `WebDriver` для
`driver.web.WebDriver` и `AppiumDriver` для `driver.mobile.*`.

## Contents (Содержание)

- [Загрузка конфигурации](#загрузка-конфигурации)
- [Минимальная конфигурация](#минимальная-конфигурация)
- [Main](#main)
- [WebDriver](#webdriver)
- [AppiumDriver](#appiumdriver)
- [Опции браузеров](#опции-браузеров)
- [Screenshot](#screenshot)
- [Файлы и каталоги скриншотов](#файлы-и-каталоги-скриншотов)
- [Формат и качество скриншота ошибки](#формат-и-качество-скриншота-ошибки)
- [PreloaderElements](#preloaderelements)
- [DatabaseList](#databaselist)
- [UserList](#userlist)
- [Репортёры](#репортёры)
- [Полные примеры](#полные-примеры)
- [Устаревшие параметры `Screenshot`](#устаревшие-параметры-screenshot)

## Загрузка конфигурации

- имя файла передаётся аргументом запуска `-configuration`:
  `./gradlew :example-web-tests:run --args="-configuration=configuration.json"`; без аргумента используется
  `configuration.json`;
- файл — это ресурс в classpath, поэтому он размещается в `src/main/resources` модуля с тестами; путь в
  файловой системе не поддерживается;
- неизвестные блоки и параметры игнорируются, отсутствующий необязательный параметр принимает значение по
  умолчанию;
- отсутствующий блок оставляет список или словарь соответствующих настроек пустым, например отсутствующий
  `UserList` или `PreloaderElements` означает, что пользователи или прелоадеры не зарегистрированы;
- файлы, на которые ссылается конфигурация (`executeJavaScriptBeforeScreenshot` и
  `executeJavaScriptAfterScreenshot`), должны существовать в ресурсах, иначе конфигурация не читается и
  запуск не начинается.

## Минимальная конфигурация

Наименьшая конфигурация для веб-тестов, она использует значения по умолчанию остальных параметров:

```json
{
  "Main": {
    "name": "WebTest",
    "threads": 2,
    "driverImpl": "driver.web.WebDriver",
    "reporterImpl": "reporter.allure.AllureReporter",
    "testSource": "TestList",
    "consoleLogLevel": "INFO"
  },
  "WebDriver": {
    "browser": "Chrome",
    "url": "https://www.saucedemo.com/",
    "remoteAddress": "http://localhost:4444/wd/hub",
    "pageLoadTimeout": 20000,
    "elementTimeout": 10000
  }
}
```

## Main

| Параметр | Тип | Обязательный | По умолчанию | Описание |
|----------|-----|:------------:|--------------|----------|
| `name` | строка | ✅ | — | Имя запуска, читается и хранится, репортёры текущей версии его не используют |
| `threads` | целое | ✅ | — | Число одновременно выполняемых тестов; аргумент запуска `-threads` его переопределяет |
| `driverImpl` | строка | ✅ | — | Класс драйвера: `driver.web.WebDriver`, `driver.mobile.AndroidAppiumDriver` или `driver.mobile.IOSAppiumDriver` |
| `reporterImpl` | строка или массив строк | ✅ | — | Класс или список классов репортёров, например `reporter.allure.AllureReporter` |
| `testSource` | строка | ✅ | — | Класс списка тестов, реализующий `test.TestList`; имя класса в пакете по умолчанию или полное имя класса |
| `consoleLogLevel` | строка | ✅ | — | Уровень консольного лога: `DEBUG`, `INFO`, `WARN` или `ERROR`, без учёта регистра |

Примечания:

- `threads` должен присутствовать в файле даже тогда, когда передан аргумент `-threads`, аргумент только
  заменяет значение, прочитанное из файла;
- `driverImpl` выбирает блок драйвера, который читается из конфигурации: значение, содержащее `driver.web`,
  читает `WebDriver`, значение, содержащее `driver.mobile`, читает `AppiumDriver`;
- репортёры, не перечисленные в `reporterImpl`, не включаются, и их блоки не читаются;
- неизвестное значение `consoleLogLevel` записывается в лог как предупреждение, а уровень остаётся `INFO`;
  текст предупреждения называет `WARN`, что не меняет используемое значение.

## WebDriver

Блок читается, когда `Main.driverImpl` содержит `driver.web`.

| Параметр | Тип | Обязательный | Описание |
|----------|-----|:------------:|----------|
| `browser` | строка | ✅ | Браузер: `Chrome`, `Firefox`, `Edge` или `Safari`, без учёта регистра |
| `url` | строка | ✅ | Базовый URL приложения, относительно него разрешаются URL страниц |
| `remoteAddress` | строка | ✅ | Адрес Selenium Remote WebDriver (Selenium Grid или standalone-сервер) |
| `pageLoadTimeout` | миллисекунды | ✅ | Таймаут загрузки страницы, задаётся как Selenium page load timeout и используется действием `checkLoadPage` |
| `elementTimeout` | миллисекунды | ✅ | Таймаут поиска элемента, используется `isExist`, `isNotExist`, `checkElementValue` и другими действиями над элементами |

Примечания:

- веб-драйвер всегда подключается к `remoteAddress`, локальный WebDriver не запускается;
- неизвестное значение `browser` — это ошибка конфигурации, и запуск не начинается.

## AppiumDriver

Блок читается, когда `Main.driverImpl` содержит `driver.mobile`.

| Параметр | Тип | Обязательный | Описание |
|----------|-----|:------------:|----------|
| `pageLoadTimeout` | миллисекунды | ✅ | Таймаут `checkLoadPage` и ожидания оповещения |
| `elementTimeout` | миллисекунды | ✅ | Таймаут поиска элемента |
| `viewportRect` | объект | ❌ | `{"left": 0, "top": 0, "width": 1080, "height": 2337}` — область экрана, используемая для скриншотов, свайпов и длинных скриншотов; по умолчанию запрашивается у устройства командой `mobile: viewportRect` |
| `DesiredCapabilities` | объект | ✅ | Capabilities, которые передаются Appium для каждого устройства блока |
| `devices` | объект | ✅ | Устройства, доступные для тестов: каждый ключ — имя устройства |

Устройство имеет следующие параметры:

| Параметр | Тип | Обязательный | Описание |
|----------|-----|:------------:|----------|
| `remoteAddress` | строка | ✅ | Адрес сервера Appium устройства |
| `DesiredCapabilities` | объект | ✅ | Capabilities устройства, они переопределяют capabilities блока |

Примечания:

- capabilities блока объединяются с capabilities устройства, побеждают значения устройства, поэтому
  `platformName`, `appium:app` и `appium:appPackage` (`appium:bundleId` в iOS) можно задать один раз для всех
  устройств;
- каждый выполняющийся тест занимает одно свободное устройство из списка; когда список пуст, тест ждёт
  устройство до 30 минут и падает, если устройство не возвращено;
- устройство, которое не может дважды подряд запустить сессию, исключается из пула до конца запуска;
- `viewportRect` полезен, когда команда `mobile: viewportRect` Appium недоступна или возвращает неверные
  размеры.

## Опции браузеров

Списки аргументов командной строки браузеров:

| Блок | Браузер | Применяется |
|------|---------|:-----------:|
| `ChromeOptions` | Chrome | ✅ |
| `FirefoxOptions` | Firefox | ✅ |
| `EdgeOptions` | Edge | ✅ |
| `SafariOptions` | Safari | ❌ блок читается, но аргументы драйверу не передаются |

```json
{
  "ChromeOptions": [
    "window-size=1280,1024",
    "force-device-scale-factor=1"
  ],
  "FirefoxOptions": [
    "--width=1280",
    "--height=1024"
  ],
  "EdgeOptions": [
    "window-size=1280,1024"
  ]
}
```

Примечания:

- тип блока — массив строк, каждая строка — один аргумент;
- каждый браузер читает только свой список, списки других браузеров игнорируются;
- опции передаются при создании сессии браузера, поэтому действуют на всю сессию.

## Screenshot

| Параметр | Тип | По умолчанию | Описание |
|----------|-----|--------------|----------|
| `takeScreenshotOnError` | boolean | `true` | Делает скриншот экрана для шага со статусом `FAILED` или `BROKEN` и прикрепляет его к отчёту |
| `saveBaselineIfMissing` | boolean | `false` | Сохраняет актуальный скриншот как эталон, когда файл эталона отсутствует |
| `allowableDifference` | целое | `20` | Допустимое число различающихся пикселей; большее различие сохраняет изображение с различиями и делает шаг `BROKEN` |
| `waitTimeBeforeScreenshot` | миллисекунды | `0` | Пауза перед снятием скриншота |
| `executeJavaScriptBeforeScreenshot` | путь в ресурсах | — | Файл JavaScript, который выполняется перед скриншотом; только веб |
| `executeJavaScriptAfterScreenshot` | путь в ресурсах | — | Файл JavaScript, который выполняется после скриншота; только веб |
| `expandIgnoredAreasByPixels` | целое | `0` | Расширяет каждую игнорируемую область на указанное число пикселей с каждой стороны перед сравнением |
| `baselineScreenshotDir` | путь | `""` | Каталог эталонных скриншотов |
| `actualScreenshotDir` | путь | `""` | Каталог актуальных скриншотов и скриншотов с различиями |
| `errorScreenshotFormat` | строка | `WebP` | Формат скриншотов неуспешных шагов: `JPEG`, `PNG` или `WebP`, см. [Формат и качество скриншота ошибки](#формат-и-качество-скриншота-ошибки) |
| `errorScreenshotQuality` | целое | `80` | Качество сжатия `JPEG` и `WebP` от 10 до 100 |

Примечания:

- скриншоты делает действие `checkLoadPage`, когда внутри шага вызывается `takeScreenshot { }`; параметр
  `takeScreenshotOnError` охватывает скриншоты ошибок неуспешных шагов;
- `baselineScreenshotDir` и `actualScreenshotDir` обязательны для сравнения: когда хотя бы один из них
  пуст, шаг со скриншотом становится `BROKEN` с сообщением о незаданных путях;
- `executeJavaScriptBeforeScreenshot` и `executeJavaScriptAfterScreenshot` читаются как ресурсы classpath,
  поэтому значение — это полный путь в ресурсах, например `js/before_screenshot.js`; файлы должны
  существовать, иначе конфигурация не читается;
- `waitTimeBeforeScreenshot` используется всеми драйверами, страница также может задать свой
  `waitTimeBeforeScreenshot` в данных страницы;
- `expandIgnoredAreasByPixels` применяется к игнорируемым областям страницы (`ignoredElements`,
  `ignoredRectangles`) до сравнения изображений.

### Файлы и каталоги скриншотов

Скриншоты хранятся в подкаталогах заданных каталогов, имя файла строится из идентификатора теста и пути
шага:

| Файл | Путь | Формат |
|------|------|--------|
| Эталонный | `<baselineScreenshotDir>/<testId>/<parentId>_<stepId>.png` | PNG |
| Актуальный | `<actualScreenshotDir>/<sessionId>/<testId>/<parentId>_<stepId>.png` | PNG |
| С различиями | `<actualScreenshotDir>/<sessionId>/<testId>/<parentId>_<stepId>_marked.png` | PNG |

- `<testId>` — идентификатор теста из `@TestCase(id = "<id>", name = "<name>")`;
- `<parentId>` — путь родительских шагов, в котором точки заменены на подчёркивания: шаг `02` внутри шага
  `01` теста `TEST_01` даёт `TEST_01_01_02.png`, шаг самого теста даёт `TEST_01_02.png`;
- `<sessionId>` — метка времени запуска (`MainConfig.sessionId`), поэтому у каждого запуска свой каталог
  актуальных скриншотов;
- каталоги создаются автоматически, файл эталона также записывается, когда включён `saveBaselineIfMissing`;
- файл с различиями записывается только тогда, когда различие больше `allowableDifference`;
- шаг, у которого отсутствует файл эталона, становится `BROKEN` (файл сохраняется, когда включён
  `saveBaselineIfMissing`), поэтому первый запуск с новой страницей создаёт файлы эталонов и помечает эти
  шаги `BROKEN`.

### Формат и качество скриншота ошибки

`errorScreenshotFormat` задаёт формат скриншотов, прикрепляемых к неуспешным шагам: `JPEG`, `PNG` или
`WebP`, без учёта регистра. По умолчанию `WebP`. Формат действует для каждого включённого репортёра:
скриншота, хранимого в базе данных, файла, прикрепляемого к отчёту Allure, и файла рядом с отчётом CSV.

`errorScreenshotQuality` задаёт качество сжатия `JPEG` и `WebP` в процентах от 10 до 100. По умолчанию 80.
На `PNG` он не влияет: этот формат всегда хранится без потерь.

- Формат, отличный от `JPEG`, `PNG` и `WebP`, заменяется на `WebP`, а в лог записывается предупреждение с
  именем параметра и значением. Запуск продолжается.
- Качество вне диапазона 10-100 ограничивается ближайшей границей, а в лог записывается предупреждение с
  именем параметра и значением. Запуск продолжается.
- Дробное число усекается до целого перед проверкой диапазона.
- Качество, которое не удаётся прочитать как целое, например нечисловая или пустая строка, — это ошибка
  конфигурации, и запуск не начинается.
- Скриншоты сравнения (`actual`, `baseline`, `diff`) всегда сохраняются как файлы PNG и сохраняют тип
  вложения `image/png` независимо от этих параметров.

## PreloaderElements

Локаторы прелоадеров, которые пережидает действие `checkLoadPage`:

```json
{
  "PreloaderElements": [
    "//div[contains(@class,'example-preloader')]",
    "//*[@resource-id='com.example.app:id/progress']"
  ]
}
```

- список содержит XPath-локаторы, тип локатора для элементов этого блока не задаётся;
- страница считается загруженной, когда ни один из элементов не отображается в вебе и iOS и когда ни один
  из них не найден в Android;
- проверка пропускается вызовом `skipPreloaderCheck()` внутри шага `checkLoadPage`;
- отсутствующий блок означает, что проверка прелоадера не выполняется.

## DatabaseList

Базы данных, доступные действию `executeSql`:

```json
{
  "DatabaseList": {
    "TestDatabase1": {
      "url": "jdbc:postgresql://db_host_1:5432/db_1",
      "username": "db_user_1",
      "password": "db_password_1",
      "description": "Test database 1"
    }
  }
}
```

| Параметр | Тип | Обязательный | Описание |
|----------|-----|:------------:|----------|
| `url` | строка | ✅ | JDBC-URL базы данных |
| `username` | строка | ✅ | Пользователь базы данных |
| `password` | строка | ✅ | Пароль базы данных |
| `description` | строка | ✅ | Описание базы данных, хранится вместе с записью |

Примечания:

- ключ блока — имя, которое передаётся в `executeSql("TestDatabase1") { ... }`;
- все четыре поля читаются как строки, и отсутствующее поле не является ошибкой конфигурации: оно читается
  как текст `null`, поэтому отсутствующий `url`, `username` или `password` приводит к сбою позже, при
  открытии соединения;
- `DatabaseList` не зависит от блока `DatabaseReporter`: первый используется тестами, второй сохраняет
  результаты запуска.

## UserList

Пользователи, доступные действию `importUser`:

```json
{
  "UserList": {
    "User1": {
      "login": "user_login_1",
      "password": "user_password_1"
    }
  }
}
```

- ключ блока — имя, которое передаётся в `importUser("User1", "user")`;
- имена полей свободные, каждое поле становится переменной хранилища теста с именем `<prefix>_<field>`,
  поэтому пример выше даёт `user_login` и `user_password`;
- значения всех полей читаются как строки.

## Репортёры

Блоки репортёров — `AllureReporter`, `CsvReporter` и `DatabaseReporter`. Они читаются только тогда, когда
репортёр перечислен в `Main.reporterImpl`:

```json
{
  "Main": {
    "reporterImpl": [
      "reporter.allure.AllureReporter",
      "reporter.csv.CsvReporter"
    ]
  },
  "AllureReporter": {
    "reportDir": "/home/user/reports/allure-results"
  },
  "CsvReporter": {
    "reportDir": "/home/user/reports/csv-results"
  }
}
```

Параметры каждого репортёра, каталоги по умолчанию и требования репортёра Database:
[reporter_usage.md](reporter_usage.md).

## Полные примеры

### Пример конфигурации для веб-тестов

```json
{
  "Main": {
    "name": "WebTest",
    "threads": 5,
    "driverImpl": "driver.web.WebDriver",
    "reporterImpl": "reporter.allure.AllureReporter",
    "testSource": "TestList",
    "consoleLogLevel": "DEBUG"
  },
  "Screenshot": {
    "takeScreenshotOnError": true,
    "errorScreenshotFormat": "WebP",
    "errorScreenshotQuality": 80,
    "saveBaselineIfMissing": true,
    "allowableDifference": 20,
    "waitTimeBeforeScreenshot": 0,
    "executeJavaScriptBeforeScreenshot": "js/before_screenshot.js",
    "executeJavaScriptAfterScreenshot": "js/after_screenshot.js",
    "baselineScreenshotDir": "/home/user/Screenshots/Web/template",
    "actualScreenshotDir": "/home/user/Screenshots/Web/current"
  },
  "WebDriver": {
    "browser": "Chrome",
    "url": "https://www.example.com/",
    "remoteAddress": "http://localhost:4444/wd/hub",
    "pageLoadTimeout": 20000,
    "elementTimeout": 10000
  },
  "ChromeOptions": [
    "window-size=1280,1024",
    "force-device-scale-factor=1"
  ],
  "FirefoxOptions": [
    "--width=1280",
    "--height=1024"
  ],
  "PreloaderElements": [
    "//div[contains(@class,'example-preloader')]"
  ],
  "DatabaseList": {
    "TestDatabase1": {
      "url": "jdbc:postgresql://db_host_1:5432/db_1",
      "username": "db_user_1",
      "password": "db_password_1",
      "description": "Test database 1"
    },
    "TestDatabase2": {
      "url": "jdbc:postgresql://db_host_2:5432/db_2",
      "username": "db_user_2",
      "password": "db_password_2",
      "description": "Test database 2"
    }
  },
  "UserList": {
    "User1": {
      "login": "user_login_1",
      "password": "user_password_1"
    },
    "User2": {
      "login": "user_login_2",
      "password": "user_password_2"
    }
  }
}
```

### Пример конфигурации для тестов Android

```json
{
  "Main": {
    "name": "AndroidTest",
    "threads": 2,
    "driverImpl": "driver.mobile.AndroidAppiumDriver",
    "reporterImpl": "reporter.allure.AllureReporter",
    "testSource": "TestList",
    "consoleLogLevel": "DEBUG"
  },
  "Screenshot": {
    "takeScreenshotOnError": true,
    "errorScreenshotFormat": "WebP",
    "errorScreenshotQuality": 80,
    "saveBaselineIfMissing": true,
    "allowableDifference": 20,
    "waitTimeBeforeScreenshot": 0,
    "baselineScreenshotDir": "/home/user/Screenshots/Android/template",
    "actualScreenshotDir": "/home/user/Screenshots/Android/current"
  },
  "AppiumDriver": {
    "pageLoadTimeout": 20000,
    "elementTimeout": 10000,
    "DesiredCapabilities": {
      "platformName": "ANDROID",
      "appium:platformVersion": "13.0",
      "appium:app": "/home/user/Android/apk/some-app.apk",
      "appium:automationName": "UIAutomator2",
      "appium:fullReset": true,
      "appium:enableMultiWindows": true,
      "appium:newCommandTimeout": 90
    },
    "devices": {
      "AndroidEmulator1": {
        "remoteAddress": "http://localhost:4723",
        "DesiredCapabilities": {
          "appium:deviceName": "Android_13_1",
          "appium:udid": "emulator-5554",
          "appium:systemPort": 8200
        }
      },
      "AndroidEmulator2": {
        "remoteAddress": "http://localhost:4724",
        "DesiredCapabilities": {
          "appium:deviceName": "Android_13_2",
          "appium:udid": "emulator-5556",
          "appium:systemPort": 8201
        }
      }
    }
  },
  "DatabaseList": {
    "TestDatabase1": {
      "url": "jdbc:postgresql://db_host_1:5432/db_1",
      "username": "db_user_1",
      "password": "db_password_1",
      "description": "Test database 1"
    }
  },
  "UserList": {
    "User1": {
      "login": "user_login_1",
      "password": "user_password_1"
    }
  }
}
```

### Пример конфигурации для тестов iOS

```json
{
  "Main": {
    "name": "iOSTest",
    "threads": 2,
    "driverImpl": "driver.mobile.IOSAppiumDriver",
    "reporterImpl": "reporter.allure.AllureReporter",
    "testSource": "TestList",
    "consoleLogLevel": "DEBUG"
  },
  "Screenshot": {
    "takeScreenshotOnError": true,
    "errorScreenshotFormat": "WebP",
    "errorScreenshotQuality": 80,
    "saveBaselineIfMissing": true,
    "allowableDifference": 20,
    "waitTimeBeforeScreenshot": 0,
    "baselineScreenshotDir": "/home/user/Screenshots/iOS/template",
    "actualScreenshotDir": "/home/user/Screenshots/iOS/current"
  },
  "AppiumDriver": {
    "pageLoadTimeout": 20000,
    "elementTimeout": 10000,
    "DesiredCapabilities": {
      "platformName": "iOS",
      "appium:platformVersion": "17.2",
      "appium:app": "/Users/user/iOS/SomeApplication.app",
      "appium:automationName": "XCUITest",
      "appium:fullReset": false,
      "appium:newCommandTimeout": 90
    },
    "devices": {
      "Simulator1": {
        "remoteAddress": "http://localhost:4723",
        "DesiredCapabilities": {
          "appium:deviceName": "iPhone 15 (1)",
          "appium:udid": "3e59b38f-578e-43ab-9c6d-f5758fbfc672"
        }
      },
      "Simulator2": {
        "remoteAddress": "http://localhost:4724",
        "DesiredCapabilities": {
          "appium:deviceName": "iPhone 15 (2)",
          "appium:udid": "af6aad40-b2e7-442c-b707-be3950d633d6"
        }
      }
    }
  },
  "DatabaseList": {
    "TestDatabase1": {
      "url": "jdbc:postgresql://db_host_1:5432/db_1",
      "username": "db_user_1",
      "password": "db_password_1",
      "description": "Test database 1"
    }
  },
  "UserList": {
    "User1": {
      "login": "user_login_1",
      "password": "user_password_1"
    }
  }
}
```

## Устаревшие параметры `Screenshot`

Устаревшие параметры `currentScreenshotDir`, `templateScreenshotDir` и `saveTemplateIfMissing` всё ещё
принимаются. Для каждого из них в лог записывается предупреждение об устаревании. Если заданы и новый, и
устаревший параметр, побеждает новый.

| Устаревший параметр | Замена |
|---------------------|--------|
| `currentScreenshotDir` | `actualScreenshotDir` |
| `templateScreenshotDir` | `baselineScreenshotDir` |
| `saveTemplateIfMissing` | `saveBaselineIfMissing` |
