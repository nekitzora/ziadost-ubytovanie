# Гайд: как собран прототип «Žiadosť o ubytovanie»

> **Версия 2.** Разделы 0–9 описывают первую версию (hello world). Инфраструктура (Docker Compose, Keycloak, WireMock, Dockerfile, `application.yml`) осталась той же, а приложение выросло до полноценного прототипа. Что изменилось, описано в **разделе 11** в конце.

Цель прототипа (из главы «Prototyp» в `ziadost_ubytovanie_kompletny.docx`): поднять **весь выбранный стек** и показать, что части связаны между собой. Бизнес-логики почти нет, это hello world, который проходит через каждую технологию.

```
Браузер ──► app (Spring Boot + Thymeleaf + Bootstrap) :8080
              │  вход (OIDC)        ──► keycloak :8180   (заменяет университетскую систему аутентификации, 2FA, роли)
              │  REST-запрос        ──► ais (WireMock) :8089 (заменяет AIS: VŠP, ročník, program)
              │  JPA / JDBC         ──► db (PostgreSQL) :5432
Всё поднимается одной командой: docker compose up
```

---

## 0. Что нужно установить

Только **Docker Desktop**. Java и Maven ставить не нужно: приложение собирается внутри Docker-контейнера (см. шаг 5).
IntelliJ IDEA нужна только для того, чтобы удобно редактировать код.

---

## 1. Структура проекта

```
ziadost_ubit/
├── docker-compose.yml          ← описывает все 4 сервиса
├── keycloak/
│   └── realm-ubyt.json         ← realm: роли, пользователи, клиент, 2FA
├── wiremock/
│   └── mappings/students.json  ← фейковые ответы AIS
└── app/                        ← Spring Boot приложение
    ├── Dockerfile
    ├── pom.xml
    └── src/main/
        ├── java/sk/euba/ubyt/
        │   ├── UbytApplication.java      ← точка входа
        │   ├── SecurityConfig.java       ← вход через Keycloak, роли
        │   ├── AisClient.java            ← REST-клиент к AIS
        │   ├── Prihlasenie.java          ← JPA-сущность (таблица в PostgreSQL)
        │   ├── PrihlasenieRepository.java
        │   └── HomeController.java       ← страницы /, /home, /admin
        └── resources/
            ├── application.yml           ← настройки БД, Keycloak, AIS
            └── templates/                ← Thymeleaf + Bootstrap
                ├── index.html
                ├── home.html
                └── admin.html
```

---

## 2. PostgreSQL (база данных)

В `docker-compose.yml`:

```yaml
db:
  image: postgres:16.4
  environment:
    POSTGRES_DB: ubyt
    POSTGRES_USER: ubyt
    POSTGRES_PASSWORD: ubyt
  ports: ["5432:5432"]
  healthcheck:
    test: ["CMD-SHELL", "pg_isready -U ubyt"]
```

- При первом старте контейнер сам создаёт базу `ubyt` и пользователя `ubyt/ubyt`.
- `healthcheck` нужен затем, чтобы приложение запускалось только после того, как БД действительно готова (`depends_on: condition: service_healthy`).
- Таблицы вручную не создаём: Spring/Hibernate создаёт их сам из Java-классов (`ddl-auto: update` в `application.yml`).

---

## 3. Keycloak (симуляция университетской аутентификации)

### 3.1 Контейнер

```yaml
keycloak:
  image: quay.io/keycloak/keycloak:26.0.5
  command: start-dev --import-realm
  environment:
    KC_BOOTSTRAP_ADMIN_USERNAME: admin
    KC_BOOTSTRAP_ADMIN_PASSWORD: admin
    KC_HOSTNAME: http://localhost:8180
    KC_HOSTNAME_BACKCHANNEL_DYNAMIC: "true"
  volumes:
    - ./keycloak:/opt/keycloak/data/import
  ports: ["8180:8080"]
```

- `start-dev`: режим разработки (без HTTPS, встроенная БД).
- `--import-realm` + volume: при старте Keycloak читает `keycloak/realm-ubyt.json`, так что realm не нужно настраивать руками через UI.
- `KC_HOSTNAME` + `KC_HOSTNAME_BACKCHANNEL_DYNAMIC`: самая хитрая часть, см. раздел 3.3.

### 3.2 Realm (`keycloak/realm-ubyt.json`)

Что в нём настроено:

| Что | Зачем |
|---|---|
| realm `ubyt` | отдельное «пространство» пользователей для нашего приложения |
| роли `student`, `admin` | роли из требований (S.01) |
| клиент `ubyt-app` с secret `ubyt-secret` | наше Spring-приложение регистрируется в Keycloak как OIDC-клиент |
| `redirectUris: http://localhost:8080/*` | куда Keycloak может вернуть пользователя после входа |
| protocol mapper `realm-roles` → claim `roles` | кладёт роли пользователя в ID token, чтобы Spring их видел |
| пользователи `student1`, `admin1` | тестовые аккаунты (пароль = логин) |
| `requiredActions: ["CONFIGURE_TOTP"]` | при первом входе Keycloak требует настроить 2FA (Google/Microsoft Authenticator) |

### 3.3 Проблема двух адресов Keycloak (важно!)

Keycloak вызывают с двух разных мест:
- **браузер** открывает страницу логина по `http://localhost:8180`;
- **контейнер app** обменивает код на токен внутри Docker-сети, и для него адрес — `http://keycloak:8080` (`localhost` внутри контейнера означает сам контейнер).

Решение:
1. В Keycloak `KC_HOSTNAME=http://localhost:8180`: токены всегда выдаются с одинаковым issuer, а `BACKCHANNEL_DYNAMIC` разрешает серверу обращаться по внутреннему имени.
2. В `application.yml` адреса провайдера разделены (см. шаг 4.3): `authorization-uri` для браузера идёт через `kc.public`, а `token-uri`, `jwk-set-uri` и `user-info-uri` для сервера через `kc.internal`.

---

## 4. Spring Boot приложение

### 4.1 `pom.xml` — зависимости

| Стартер | Для чего |
|---|---|
| `spring-boot-starter-web` | веб-сервер (Tomcat) и контроллеры |
| `spring-boot-starter-thymeleaf` | HTML-шаблоны, которые рендерит сервер |
| `thymeleaf-extras-springsecurity6` | `sec:authorize` в шаблонах (показывать элементы по роли) |
| `spring-boot-starter-oauth2-client` | вход через Keycloak (OIDC) |
| `spring-boot-starter-data-jpa` + `postgresql` | работа с БД |

Parent: `spring-boot-starter-parent 3.3.5`, `java.version = 21`.

Bootstrap подключён просто через CDN в `<head>` шаблонов, без npm и без сборки фронтенда.

### 4.2 Как создать такой проект с нуля

Вариант A: https://start.spring.io → Maven, Java 21, Spring Boot 3.3.x, зависимости: *Spring Web, Thymeleaf, OAuth2 Client, Spring Data JPA, PostgreSQL Driver* → Generate → распаковать в `app/`.
Вариант B: в IntelliJ IDEA *New Project → Spring Boot*, выбрать те же зависимости.

### 4.3 `application.yml`

```yaml
kc:
  public: ${KC_PUBLIC:http://localhost:8180}     # для браузера
  internal: ${KC_INTERNAL:http://localhost:8180} # для сервера (в Docker = http://keycloak:8080)
ais:
  url: ${AIS_URL:http://localhost:8089}

spring:
  datasource:
    url: jdbc:postgresql://${DB_HOST:localhost}:5432/ubyt
    username: ubyt
    password: ubyt
  jpa.hibernate.ddl-auto: update        # Hibernate сам создаёт таблицы
  security.oauth2.client:
    registration.keycloak:
      client-id: ubyt-app
      client-secret: ubyt-secret
      authorization-grant-type: authorization_code
      redirect-uri: "{baseUrl}/login/oauth2/code/{registrationId}"
      scope: openid,profile,email
    provider.keycloak:
      authorization-uri: ${kc.public}/realms/ubyt/protocol/openid-connect/auth
      token-uri:         ${kc.internal}/realms/ubyt/protocol/openid-connect/token
      jwk-set-uri:       ${kc.internal}/realms/ubyt/protocol/openid-connect/certs
      user-info-uri:     ${kc.internal}/realms/ubyt/protocol/openid-connect/userinfo
      user-name-attribute: preferred_username
```

`${ПЕРЕМЕННАЯ:значение}` означает «взять из переменной окружения, а если её нет, то значение по умолчанию». В Docker эти переменные задаёт `docker-compose.yml`. Без Docker (при запуске из IDEA) используются значения по умолчанию через `localhost`.

### 4.4 `SecurityConfig.java`: вход и роли

```java
http.authorizeHttpRequests(a -> a
        .requestMatchers("/").permitAll()               // главная доступна всем
        .requestMatchers("/admin/**").hasRole("ADMIN")  // админка только для admin
        .anyRequest().authenticated())                  // остальное только после входа
    .oauth2Login(o -> o.defaultSuccessUrl("/home", true))
    .logout(l -> l.logoutSuccessUrl(<logout в Keycloak>));
```

Плюс бин `GrantedAuthoritiesMapper`: берёт из ID token claim `roles` (его добавляет mapper из realm) и превращает `student` → `ROLE_STUDENT`, `admin` → `ROLE_ADMIN`. Без этого Spring не знает о ролях из Keycloak.

Как проходит вход:
1. Пользователь открывает `/home`, но он не вошёл, и Spring перенаправляет его на Keycloak.
2. Keycloak спрашивает логин, пароль и код 2FA, затем возвращает пользователя на `/login/oauth2/code/keycloak?code=...`.
3. Spring на сервере меняет `code` на токены (`token-uri`), проверяет подпись (`jwk-set-uri`), создаёт сессию и отправляет на `/home`.

### 4.5 `AisClient.java`: вызов AIS

```java
RestClient.create(aisUrl).get()
    .uri("/api/students/{login}", login)
    .retrieve().body(AisStudent.class);   // JSON → record AisStudent(login, rocnik, vsp, program)
```
Если AIS не знает студента (404), метод возвращает `null`, и страница показывает «AIS nemá údaje».

### 4.6 `Prihlasenie.java` + `PrihlasenieRepository.java`: БД

- `@Entity Prihlasenie` с полями `id, login, rola, cas`. Hibernate сам создаёт таблицу `prihlasenie`.
- `PrihlasenieRepository extends JpaRepository`: методы `save`, `count`, `findAll` уже есть, писать SQL не нужно.
  `findTop20ByOrderByCasDesc()` — Spring сам строит запрос по имени метода.

### 4.7 `HomeController.java`: страницы

| URL | Что делает |
|---|---|
| `/` | `index.html`: «Hello world» и кнопка входа |
| `/home` | берёт пользователя из токена, **сохраняет вход в БД**, **запрашивает AIS**, считает баллы `B = 100 − 25 × (VŠP − 1)` (S.05 без бонусов) и отдаёт `home.html` |
| `/admin` | последние 20 входов из БД (только роль admin) |

### 4.8 Шаблоны (Thymeleaf + Bootstrap)

- `th:text="${meno}"` подставляет значение из `Model`.
- `th:if="${ais}"` / `th:unless` показывают блок по условию.
- `sec:authorize="hasRole('ADMIN')"` показывает элемент только админу.
- Классы `card`, `btn`, `badge`, `row/col-md-4` взяты из Bootstrap.

---

## 5. Сборка приложения в Docker (`app/Dockerfile`)

```dockerfile
FROM maven:3.9.9-eclipse-temurin-21 AS build   # этап 1: образ с Maven и JDK 21
WORKDIR /src
COPY pom.xml .
RUN mvn -q dependency:go-offline               # скачать зависимости (кэшируется)
COPY src src
RUN mvn -q package -DskipTests                 # собрать target/ubyt-0.0.1.jar

FROM eclipse-temurin:21-jre                    # этап 2: только JRE, образ меньше
COPY --from=build /src/target/ubyt-0.0.1.jar /app.jar
ENTRYPOINT ["java", "-jar", "/app.jar"]
```

Это multi-stage build: Maven и JDK нужны только на этапе сборки, а в итоговом образе остаётся JRE и jar.
`pom.xml` копируется отдельно, чтобы при изменении кода зависимости не скачивались заново.

---

## 6. WireMock (симуляция AIS)

```yaml
ais:
  image: wiremock/wiremock:3.9.1
  volumes: ["./wiremock:/home/wiremock"]
  ports: ["8089:8080"]
```

WireMock при старте читает все JSON из `wiremock/mappings/`. Пример ответа:

```json
{ "request":  { "method": "GET", "url": "/api/students/student1" },
  "response": { "status": 200,
                "jsonBody": { "login": "student1", "rocnik": 2, "vsp": 1.40, "program": "Hospodárska informatika" } } }
```

Чтобы добавить студента, нужно скопировать блок в `mappings`, поменять login и данные и перезапустить: `docker compose restart ais`.

---

## 7. Сервис app в compose

```yaml
app:
  build: ./app
  environment:
    DB_HOST: db                        # имена сервисов = адреса внутри Docker-сети
    KC_PUBLIC: http://localhost:8180
    KC_INTERNAL: http://keycloak:8080
    AIS_URL: http://ais:8080
  ports: ["8080:8080"]
  depends_on:
    db: { condition: service_healthy }
    keycloak: { condition: service_started }
    ais: { condition: service_started }
```

---

## 8. Запуск и проверка

```bash
docker compose up -d --build     # собрать и запустить всё
docker compose ps                # статус контейнеров
docker compose logs -f app       # логи приложения
docker compose down              # остановить
```

Первая сборка занимает несколько минут (скачиваются образы и зависимости Maven). Keycloak поднимается ~30 с.

Проверка по критериям прототипа:

| Критерий | Как проверить | Результат |
|---|---|---|
| 1. Вход через Keycloak с 2FA, функции по роли | открыть http://localhost:8080 → войти `student1/student1` → настроить Authenticator | «Hello, Anna Študentová!», бейдж *Študent*; `/admin` → 403 |
| 2. Данные из AIS | карточка «AIS (WireMock)» | program, ročník 2, VŠP 1.4 |
| 3. Расчёт баллов | та же карточка | Body: 90.00 |
| 4. Изменение порядка по сравнению с прошлым днём | — | **ещё не сделано** (это следующий шаг) |
| БД | карточка «PostgreSQL» | счётчик входов растёт с каждым входом |

Прямая проверка AIS: http://localhost:8089/api/students/student1

---

## 9. Проблемы и решения (можно взять в раздел «Problémy a riešenia»)

| Проблема | Решение |
|---|---|
| Java и Maven не установлены локально | сборка внутри Docker (multi-stage `Dockerfile`) |
| `docker` не мог подключиться к daemon | не был запущен Docker Desktop, его нужно запустить |
| Приложение падало при старте: `redirectUri cannot be empty` | без `issuer-uri` Spring не задаёт redirect-uri сам; добавлено `redirect-uri: "{baseUrl}/login/oauth2/code/{registrationId}"` |
| Keycloak с разными адресами для браузера (`localhost:8180`) и контейнера (`keycloak:8080`) | `KC_HOSTNAME` + `KC_HOSTNAME_BACKCHANNEL_DYNAMIC`, в Spring раздельные public/internal URI |
| Spring не видел роли из Keycloak | protocol mapper `roles` в ID token + `GrantedAuthoritiesMapper` |
| Нужно сбросить 2FA или пользователей | `docker compose up -d --force-recreate keycloak`: realm импортируется заново |

---

## 10. Что делать дальше

- Критерий 4: таблица `poradie_snapshot` (раз в день сохранять порядок через `@Scheduled`) и показывать разницу по сравнению с вчерашним днём.
- Сущность `Ziadost` и форма подачи заявки (S.03, S.04).
- Бонусы Bs/Bz в формуле баллов (S.05).

*(Всё из этого списка сделано в версии 2, см. ниже.)*

---

## 11. Версия 2: полноценный прототип по DNR

### 11.1 Структура кода

```
app/src/main/java/sk/euba/ubyt/
├── UbytApplication.java, SecurityConfig.java   ← запуск (+ @EnableScheduling), вход, роли, выход
├── domain/    ← JPA-сущности из ERD + перечисления и правила
│   ├── Student, Administrator, ObdobiePodavania, Ziadost, Odvolanie,
│   │   DovodOdvolania, DennePoradie, ZaznamZmeny, Notifikacia
│   ├── StavZiadosti, StavOdvolania, VysledokOdvolania, Kanal   (enum)
│   └── BodovaTabulka (формула баллов), Lehoty (10 дней / 15 рабочих дней), Format
├── repo/      ← Spring Data репозитории (по одному на сущность)
├── service/   ← бизнес-логика
│   ├── AisClient         – REST к WireMock (студент, все студенты, программы)
│   ├── PoradieService    – пересчёт баллов и места, ночная запись места (@Scheduled 00:00)
│   ├── ZiadostService    – проверки (a)–(d) и подача заявки
│   ├── OdvolanieService  – подача апелляции и решение по ней
│   ├── AdminService      – исправление данных, ручное место, решение, период подачи
│   ├── NotifikaciaService – «отправка» уведомления выбранным каналом (запись в БД)
│   └── DataSeeder        – тестовые данные при первом запуске
└── web/       ← контроллеры StudentController, AdminController, HomeController, GlobalModel
```

Сущности 1:1 повторяют концептуальную модель из DNR (раздел «Konceptuálny dátový model»).

### 11.2 Как требования превратились в код

| Требование | Где реализовано |
|---|---|
| S.01 роли | `SecurityConfig`: `/student/**` → `ROLE_STUDENT`, `/admin/**` → `ROLE_ADMIN`. У студента в URL нет ID, он всегда видит только свою заявку |
| S.02 подача | `ZiadostService.podaj`: ročník и VŠP берутся из AIS, а не из формы |
| S.03 проверки | `ZiadostService.validuj` возвращает список ошибок с буквами (a)–(d) |
| S.04 баллы и место | `BodovaTabulka.body` + `PoradieService.prepocitaj` (баллы ↓, при равенстве раньше поданная; ручное место вставляется на свою позицию) |
| S.05 изменение места | `DennePoradie` пишется каждую полночь; изменение = место в полночь − текущее место |
| S.06 апелляция | `OdvolanieService.podaj`: максимум одна, 10 календарных дней, причина из списка или 10–1000 символов |
| S.07 уведомления | `NotifikaciaService.odosli`: канал студента, по умолчанию e-mail |
| S.08 история | `StudentController.historia`: фильтры от–до, результат, сортировка |
| S.09 админ | `AdminService`: сравнение с AIS, исправление и ручное место только с причиной + `ZaznamZmeny` |
| E.08 | у апелляции срок решения 15 рабочих дней, просроченные помечены «Po lehote» |

### 11.3 Тестовые данные (`DataSeeder`)

Работает один раз, если таблица студентов пустая:
1. Ждёт WireMock и берёт из AIS всех 43 студентов (`GET /api/students`). Сами данные AIS сгенерированы скриптом один раз и лежат в `wiremock/mappings/students.json`.
2. Создаёт 2 администраторов, 4 причины апелляции и 3 периода подачи: два прошлых года и текущий, который **считается от сегодняшней даты** (−30 / +21 день), поэтому подача всегда открыта.
3. Прошлые годы: заявки ~40–60 % студентов, все с решением, часть с апелляциями.
4. Текущий год: заявки всех, кроме `student2`. Дальше добавляются специальные случаи, чтобы показать функции:
   - 4 заявки поданы «сегодня после полуночи», из них 2 с баллами выше, чем у `student1`, поэтому у него видно ухудшение места;
   - 4 заявки расходятся с AIS (VŠP или ročník), это жёлтая подсветка у админа;
   - 3 исправления админом с записью в журнале и 1 ручное место (6.) с причиной;
   - 8 принятых, 8 отклонённых заявок, отклонённая заявка `student3` (3 дня назад, можно подать апелляцию);
   - 4 апелляции: просроченная, ожидающая, подтверждённая, изменённая;
   - ночные записи места за 8 дней, их **вычисляют**: по заявкам, поданным до каждой полуночи;
   - уведомления по каждой смене статуса.

Сбросить данные: `docker compose down -v` и затем `docker compose up -d --build`.

### 11.4 Интерфейс

- `fragments.html`: общие части (head с Bootstrap, Bootstrap Icons и шрифтом Inter, боковое меню по роли, flash-сообщения, плашка статуса, график Chart.js).
- `static/css/app.css`: своя тема поверх Bootstrap (тёмная боковая панель, карточки, плашки статусов, адаптив до телефона).
- Студент: Prehľad (плитки, график места, анонимная таблица соседей, расчёт баллов, AIS, уведомления), Žiadosť (форма + живой подсчёт баллов на JS), Odvolanie (выбор причины, счётчик символов, таймлайн), História, Notifikácie.
- Админ: Žiadosti a poradie (статистика, поиск, фильтр, таблица), детальная страница заявки (сравнение с AIS, исправление, ручное место, решение, журнал, график), Odvolania, Obdobie podávania, Záznamy o zmenách, Odoslané notifikácie.

### 11.5 Проблемы версии 2 и их решения

| Проблема | Решение |
|---|---|
| `th:if` и `th:replace` на одном элементе: `th:if` игнорируется, потому что вставка фрагмента в Thymeleaf имеет более высокий приоритет | обернуть: `<th:block th:if="…"><span th:replace="…"></span></th:block>` |
| `th:onclick` со строкой: Thymeleaf 3.1 из соображений безопасности запрещает строковые выражения в обработчиках событий | ссылка в `th:data-href`, а в `onclick` только `location.href=this.dataset.href` |
| После выхода Keycloak спрашивал «Do you want to log out?» | в URL выхода передаётся `id_token_hint` (`SecurityConfig`) |
| Время в контейнере было UTC | `TZ: Europe/Bratislava` в `docker-compose.yml` |
| Lombok в Maven | зависимость + `annotationProcessorPaths` в `maven-compiler-plugin` |
