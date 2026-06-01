# ООО ЧитайГород

Веб-приложение книжного магазина на Spring Boot 3, Thymeleaf и H2 (файловая БД).

## Требования

- Java 17+
- Maven 3.8+ (или обёртка `mvnw`)

## Запуск на Windows

Дважды щёлкните `run.cmd` **или** в cmd:

```cmd
cd c:\Users\lyash\Documents\demo_ekz
run.cmd
```

Если в системе несколько Java, перед запуском укажите JDK 17+:

```cmd
set JAVA_HOME=C:\Program Files\Java\jdk-21.0.10
set PATH=%JAVA_HOME%\bin;%PATH%
mvnw.cmd spring-boot:run
```

Проверка: `java -version` должна показать **17, 21 или новее**, не 1.8.

## Запуск на Linux

```bash
chmod +x mvnw
./mvnw spring-boot:run
```

Приложение: http://localhost:8080

## Учётные записи (после первого запуска)

| Логин   | Пароль      | Роль    |
|---------|-------------|---------|
| admin   | admin123    | ADMIN   |
| manager | manager123  | MANAGER |
| client  | client123   | CLIENT  |

Кнопка «Продолжить как гость» — роль GUEST.

## Импорт данных

При первом запуске `DatabaseInitializer` читает CSV из каталога `import/` в корне проекта.

### Свои CSV из задания (UTF-8, разделитель `;`)

Подробно: **`README_MISHA.md`**.

**Windows:**

```cmd
convert.cmd -SourceDir "2026\Вариант 1\Данные\import"
rmdir /s /q data
run.cmd
```

**Linux:**

```bash
chmod +x convert.sh scripts/convert-import.sh
./convert.sh -SourceDir "2026/Вариант 1/Данные/import"
rm -rf data
./mvnw spring-boot:run
```

Настройка колонок: `scripts/import-mapping.json`.

## H2 Console

http://localhost:8080/h2-console  
JDBC URL: `jdbc:h2:file:./data/chitaygorod`
