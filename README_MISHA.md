# README_MISHA — шпаргалка по проекту «ООО ЧитайГород»

Документ для **быстрых правок «навесного»** (импорт, внешний вид, тексты, настройки) **без лезания в ядро**, если это не обязательно.

---

## 1. Дерево проекта (что где лежит)

```
demo_ekz/
├── README.md              # Краткий запуск
├── README_MISHA.md        # Этот файл
├── pom.xml                # Зависимости Maven (ядро — не трогать без нужды)
├── mvnw, mvnw.cmd         # Maven Wrapper
├── run.cmd                # Запуск на Windows
├── convert.cmd            # Конвертер CSV → import (Windows)
├── convert.sh             # Конвертер CSV → import (Linux)
│
├── import/                # ★ ГОТОВЫЕ CSV для загрузки в БД (после convert)
│   ├── roles.csv
│   ├── categories.csv
│   ├── manufacturers.csv
│   ├── suppliers.csv
│   ├── users.csv
│   └── products.csv
│
├── scripts/               # ★ НАСТРОЙКА ИМПОРТА из «чужих» CSV
│   ├── import-mapping.json    # Синонимы колонок и имён файлов
│   ├── convert-import.py      # Логика конвертации (Linux + Windows)
│   ├── convert-import.sh      # Обёртка Linux
│   └── convert-import.ps1     # Запасной вариант Windows (PowerShell)
│
├── data/                  # Файловая БД H2 (создаётся при запуске; удалить = сброс)
│
├── 2026/                  # Материалы экзамена (исходные таблицы задания)
│   └── Вариант 1/Данные/import/   # Tovar.csv, user_import.csv и т.д.
│
└── src/main/
    ├── java/ru/chitaygorod/chitaigorod/
    │   ├── ChitaiGorodApplication.java     # Точка входа (ядро)
    │   ├── entity/          # Таблицы БД (менять только если нужно новое поле)
    │   ├── repository/      # Доступ к БД (ядро)
    │   ├── service/         # Бизнес-логика (частично «навесное»)
    │   ├── controller/      # URL и страницы (тексты ошибок, редиректы)
    │   ├── config/
    │   │   ├── DatabaseInitializer.java   # ★ Импорт из import/ при старте
    │   │   ├── WebMvcConfig.java
    │   │   └── interceptor/AuthInterceptor.java
    │   ├── dto/             # Форма товара
    │   ├── session/         # Данные пользователя в сессии
    │   └── util/            # CsvParser, ExcelParser (вспомогательные)
    │
    └── resources/
        ├── application.properties   # ★ Порт, путь к БД, флаги
        ├── static/
        │   └── images/
        │       ├── picture.png           # Заглушка без фото
        │       └── products/             # Сюда класть 1.jpg, 2.jpg из задания
        └── templates/       # ★ ВЕСЬ ВНЕШНИЙ ВИД САЙТА
            ├── login.html
            ├── products.html
            └── product-form.html
```

**Ядро** (лезть осторожно): `entity/`, `repository/`, большая часть `service/`, `DatabaseInitializer` (если не меняете формат `import/`).

**«Навесное»** (правите чаще всего): `import/`, `scripts/import-mapping.json`, `templates/*.html`, `static/`, `application.properties`, `convert.*`.

---

## 2. Запуск

### Windows

```cmd
run.cmd
```

Перед первым импортом новых данных:

```cmd
convert.cmd -SourceDir "2026\Вариант 1\Данные\import"
rmdir /s /q data
run.cmd
```

### Linux

```bash
chmod +x mvnw convert.sh scripts/convert-import.sh
./convert.sh -SourceDir "2026/Вариант 1/Данные/import"
rm -rf data
./mvnw spring-boot:run
```

Сайт: http://localhost:8080

---

## 3. Импорт данных — три уровня

### Уровень A (рекомендуется): ваш CSV → скрипт → `import/`

1. Excel из задания сохранить как **CSV UTF-8**, разделитель **`;`**.
2. Положить в папку (например `2026/.../import/`).
3. Запустить конвертер (см. выше).
4. Удалить `data/`, перезапустить приложение.

**Менять колонки «чужого» файла** — только файл:

### `scripts/import-mapping.json`

| Секция | Назначение |
|--------|------------|
| `filePatterns.products` | Подстроки в имени файла товаров (`tovar`, `товар`…) |
| `filePatterns.users` | Подстроки для пользователей (`user`, `пользов`…) |
| `columns.products.*` | Список возможных **заголовков** колонок Excel → поле БД |
| `columns.users.*` | То же для user_import |
| `roleAliases` | «Администратор» → `ADMIN` и т.д. |

**Поля товара в mapping** (ключ → что попадёт в `products.csv`):

| Ключ в JSON | Колонка в `import/products.csv` | Сущность Product |
|-------------|-----------------------------------|------------------|
| `name` | name | название |
| `description` | description | описание |
| `price` | price | цена |
| `unit` | unit | ед. изм. |
| `quantityInStock` | quantityInStock | остаток |
| `discountPercentage` | discountPercentage | скидка % |
| `categoryName` | categoryName | категория (справочник) |
| `manufacturerName` | manufacturerName | производитель |
| `supplierName` | supplierName | поставщик |
| `photoPath` | photoPath | путь к фото |
| `article` | *(пока не используется в БД)* | артикул из Tovar |

**Поля пользователя:**

| Ключ | CSV users | Примечание |
|------|-----------|------------|
| `login` | login | |
| `password` | password | |
| `fullName` | fullName | ФИО в шапке |
| `roleName` | roleName | `ADMIN`, `MANAGER`, `CLIENT` |

**Формат готового `import/products.csv`** (его читает Java):

```text
photoPath;name;description;price;unit;quantityInStock;discountPercentage;categoryName;manufacturerName;supplierName
```

**Формат `import/users.csv`:**

```text
login;password;fullName;roleName
```

**Роли** `import/roles.csv` — одна колонка `roleName`: GUEST, CLIENT, MANAGER, ADMIN.

---

### Уровень B: править `import/*.csv` руками

После конвертации можно открыть CSV в LibreOffice/Excel и поправить строки.  
Главное: **UTF-8**, разделитель **`;`**, не ломать порядок колонок.

---

### Уровень C (ядро): `DatabaseInitializer.java`

Файл: `src/main/java/.../config/DatabaseInitializer.java`

| Что менять | Зачем |
|------------|--------|
| `IMPORT_DIR = "import"` | Другая папка с CSV |
| `importProducts()` — индексы `row[0]`…`row[9]` | Другой порядок колонок **без** конвертера |
| `readTableFile(importPath, "products")` | Другое имя файла (`Tovar` → нужно `products`) |
| `isHeaderLine()` | Распознавание строки-заголовка |

Импорт срабатывает **только если БД пустая** (`roleRepository.count() == 0`).  
**Сброс:** удалить каталог `data/`.

Поддерживаются `.csv` и `.xlsx` с именами: `roles`, `categories`, `manufacturers`, `suppliers`, `users`, `products`.

---

## 4. Внешний вид сайта (всё в шаблонах)

Стили и JS **внутри HTML** (отдельного `style.css` нет).

| Файл | Страница | Что править |
|------|----------|-------------|
| `templates/login.html` | Вход | Цвета, шрифт, тексты, кнопка гостя |
| `templates/products.html` | Каталог | Таблица, фильтры, JS поиска, подсветка скидок/остатка |
| `templates/product-form.html` | Добавить/изменить товар | Поля формы, валидация `alert` |

### Обязательные цвета (экзамен)

В блоке `<style>` в каждом шаблоне:

| Элемент | Цвет |
|---------|------|
| Основной фон страницы | `#FFFFFF` |
| Вторичный фон (шапка, панели) | `#ABCFCE` |
| Кнопки | `#546F94` |
| Шрифт | `Comic Sans MS` |
| Скидка > 25% (строка) | фон `#23E1EF` — класс `.high-discount` в `products.html` |
| Нет на складе | серый — класс `.out-of-stock` |
| Старая цена при скидке | красный, `line-through` — `.price-old` |
| Новая цена | чёрный — `.price-new` |

### Заголовок вкладки браузера

В контроллере в `model.addAttribute("pageTitle", "...")` или в шаблоне:

```html
<title th:text="${pageTitle}">...</title>
```

Файлы: `AuthController.java`, `ProductController.java`.

### ФИО и «Выход» в шапке

`products.html`, `product-form.html` — блок `header` / `.user-info`:

```html
<span th:text="${sessionUser.fullName}"></span>
<a th:href="@{/logout}" class="btn">Выход</a>
```

### Картинки товаров

- Заглушка: `src/main/resources/static/images/picture.png`
- Файлы из задания (`1.jpg`…): положить в `static/images/products/`
- Конвертер пишет путь вида `/images/products/1.jpg`
- В шаблоне: `th:onerror="this.src='/images/picture.png'"`

### Клиентский поиск/фильтры (без перезагрузки)

Только в `products.html`, блок `<script>` внизу.

Атрибуты строк таблицы `data-name`, `data-description`, `data-price`, `data-discounted`, `data-quantity`, `data-discount`, `data-supplier` — **не удалять**, иначе сломается JS.

### Кнопки ADMIN

```html
th:if="${sessionUser.admin}"
```

Показываются только роли `ADMIN`.

---

## 5. Тексты и сообщения (без HTML)

| Место | Файл |
|-------|------|
| Ошибка входа | `AuthController.java` → `"Неверный логин или пароль."` |
| Успех/ошибка CRUD | `ProductController.java` → flash-сообщения |
| Валидация товара | `ProductService.java` → `validateProductForm()` строки на русском |
| Ошибка в форме | `product-form.html` → `alert('Ошибка: ...')` в `<script>` |

---

## 6. Пользователи и роли

| Роль в БД | Что видит |
|-----------|-----------|
| `GUEST` | Каталог, без CRUD |
| `CLIENT` | Каталог |
| `MANAGER` | Каталог |
| `ADMIN` | Каталог + добавить/изменить/удалить |

Гость: кнопка на `login.html` → `/guest` → сессия с ФИО «Гость».

Пароли в БД **как в CSV** (без шифрования). Менять в `import/users.csv` или в `user_import` до конвертации.

---

## 7. Настройки приложения

`src/main/resources/application.properties`

| Свойство | Смысл |
|----------|--------|
| `server.port=8080` | Порт |
| `spring.datasource.url=jdbc:h2:file:./data/chitaygorod` | Файл БД |
| `spring.jpa.hibernate.ddl-auto=update` | Авто-обновление схемы |
| `spring.thymeleaf.cache=false` | `false` — видеть правки HTML без пересборки |

H2 Console: http://localhost:8080/h2-console  
JDBC URL: `jdbc:h2:file:./data/chitaygorod`

---

## 8. URL страниц (контроллеры)

| URL | Кто | Шаблон |
|-----|-----|--------|
| `/login` | Все | login.html |
| `/guest` | — | редирект на каталог |
| `/logout` | Авторизованные | редирект на login |
| `/products` | После входа | products.html |
| `/products/add` | ADMIN | product-form.html |
| `/products/edit/{id}` | ADMIN | product-form.html |
| `/products/delete/{id}` | POST, ADMIN | — |

Доступ без входа закрыт `AuthInterceptor.java` (исключения: `/login`, `/guest`, `/images/**`).

---

## 9. Удаление товара и заказы

Таблица `order_items` — если есть связь с товаром, удаление запрещено.

Сообщение: `ProductController` / `ProductService.deleteProduct()`.

Импорт заказов из `Заказ_import` **не реализован**. Для экзамена обычно достаточно пустой `order_items`.

---

## 10. Типичные задачи — куда лезть

| Задача | Куда |
|--------|------|
| Другие колонки в Excel задания | `scripts/import-mapping.json` → `convert.sh` / `convert.cmd` |
| Поменять готовый импорт | `import/*.csv` |
| Другая папка с CSV для Java | `DatabaseInitializer` → `IMPORT_DIR` |
| Цвета, шрифт, вёрстка | `templates/*.html` → `<style>` |
| Текст кнопок и заголовков | `templates/*.html` |
| Логика фильтра на странице | `products.html` → `<script>` |
| Сообщения об ошибках | `ProductService`, `AuthController`, `product-form.html` |
| Новое поле у товара | `entity/Product.java` + форма + `DatabaseInitializer` + mapping |
| Сбросить БД и перезагрузить CSV | `rm -rf data` / `rmdir data` |
| Картинки из задания | `static/images/products/` |

---

## 11. Чего не делать без необходимости

- Не менять `pom.xml`, если не нужна новая библиотека.
- Не переписывать `repository/` и `entity/` ради смены текстов на сайте.
- Не удалять `data-*` атрибуты в таблице товаров.
- Не ставить React/Vue — экзамен требует Thymeleaf + vanilla JS.

---

## 12. Порядок работы на защите / перед сдачей

1. Положить исходные CSV в папку варианта.
2. `./convert.sh -SourceDir "..."` (или `convert.cmd`).
3. Проверить `import/products.csv` (первые 2–3 строки).
4. Скопировать `*.jpg` в `static/images/products/`.
5. Удалить `data/`.
6. Запустить приложение.
7. Войти `admin` / `admin123` — проверить CRUD.
8. Проверить подсветку скидок и пустого склада.

---

*Если понадобится импорт `Заказ_import` или поле «Артикул» в БД — это уже правка `entity` + `DatabaseInitializer`, не только mapping.*
