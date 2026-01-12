# Структура Hotel Booking System

## Иерархия проекта

```
hotel-booking-system/
├── eureka-server/                    # Сервер регистрации сервисов
│   ├── src/main/java/
│   │   └── EurekaServerApplication.java
│   ├── src/main/resources/
│   │   └── application.yml           # Конфигурация Eureka (порт 8761)
│   └── pom.xml
│
├── api-gateway/                       # API Gateway для маршрутизации
│   ├── src/main/java/
│   │   ├── ApiGatewayApplication.java
│   │   ├── config/
│   │   │   ├── GatewayConfig.java    # Маршруты и фильтры
│   │   │   └── SecurityConfig.java   # Конфиг безопасности
│   │   └── security/
│   │       ├── JwtAuthenticationFilter.java
│   │       └── JwtTokenProvider.java
│   ├── src/main/resources/
│   │   └── application.yml           # Конфигурация Gateway (порт 8080)
│   └── pom.xml
│
├── hotel-service/                    # Микросервис управления отелями и номерами
│   ├── src/main/java/
│   │   ├── HotelServiceApplication.java
│   │   ├── config/
│   │   │   ├── SecurityConfig.java   # JWT валидация
│   │   │   └── ResilienceConfig.java # Circuit Breaker, Retry, Timeout
│   │   ├── controller/
│   │   │   ├── HotelController.java  # REST endpoints для отелей
│   │   │   ├── RoomController.java   # REST endpoints для номеров
│   │   │   └── RoomControllerExtended.java # Дополнительные endpoints
│   │   ├── dto/
│   │   │   ├── HotelDto.java
│   │   │   └── RoomDto.java
│   │   ├── entity/
│   │   │   ├── Hotel.java            # JPA Entity для отелей
│   │   │   └── Room.java             # JPA Entity для номеров
│   │   ├── exception/
│   │   │   ├── GlobalExceptionHandler.java # Глобальная обработка ошибок
│   │   │   └── ErrorDTO.java         # Стандартный формат ошибки
│   │   ├── mapper/
│   │   │   ├── HotelMapper.java      # MapStruct маппер
│   │   │   └── RoomMapper.java
│   │   ├── repository/
│   │   │   ├── HotelRepository.java   # JPA Repository
│   │   │   └── RoomRepository.java
│   │   ├── security/
│   │   │   ├── JwtAuthenticationFilter.java
│   │   │   └── JwtTokenProvider.java
│   │   └── service/
│   │       ├── HotelService.java     # Бизнес-логика отелей
│   │       ├── RoomService.java      # Бизнес-логика номеров (блокировка, статистика)
│   │       └── RoomServiceExtended.java # Дополнительные операции
│   ├── src/test/java/
│   │   ├── service/
│   │   │   ├── RoomServiceTest.java  # Unit тесты
│   │   │   └── RoomBlockingTest.java # Тесты блокировки номеров
│   │   └── controller/
│   │       ├── RoomControllerIntegrationTest.java
│   │       └── RoomControllerAdvancedTest.java
│   ├── src/main/resources/
│   │   ├── application.yml           # Основная конфигурация (порт 8081)
│   │   ├── application-resilience4j.yml # Resilience4j конфигурация
│   │   └── data.sql                  # Предзаполнение данных
│   └── pom.xml
│
├── booking-service/                  # Микросервис управления бронированиями
│   ├── src/main/java/
│   │   ├── BookingServiceApplication.java
│   │   ├── client/
│   │   │   └── HotelServiceClient.java # HTTP клиент для Hotel Service
│   │   ├── config/
│   │   │   ├── SecurityConfig.java   # JWT валидация
│   │   │   └── ResilienceConfig.java
│   │   ├── controller/
│   │   │   ├── BookingController.java # REST endpoints для бронирований
│   │   │   └── UserController.java    # REST endpoints для пользователей
│   │   ├── dto/
│   │   │   ├── BookingDto.java
│   │   │   ├── CreateBookingRequest.java
│   │   │   └── UserDto.java
│   │   ├── entity/
│   │   │   ├── Booking.java          # JPA Entity
│   │   │   └── User.java
│   │   ├── exception/
│   │   │   ├── GlobalExceptionHandler.java
│   │   │   └── ErrorDTO.java
│   │   ├── mapper/
│   │   │   ├── BookingMapper.java    # MapStruct маппер
│   │   │   └── UserMapper.java
│   │   ├── repository/
│   │   │   ├── BookingRepository.java # JPA Repository с методом findByBookingIdCorrelation
│   │   │   └── UserRepository.java
│   │   ├── security/
│   │   │   ├── JwtAuthenticationFilter.java
│   │   │   └── JwtTokenProvider.java
│   │   └── service/
│   │       ├── BookingService.java   # SAGA pattern, компенсация, идемпотентность
│   │       └── UserService.java      # Управление пользователями
│   ├── src/test/java/
│   │   ├── service/
│   │   │   ├── BookingServiceTest.java
│   │   │   ├── BookingServiceParallelTest.java  # Параллельные операции
│   │   │   ├── CompensationTest.java  # Тесты компенсации
│   │   │   └── UserServiceTest.java
│   │   └── controller/
│   │       ├── BookingControllerIntegrationTest.java
│   │       └── BookingControllerAdvancedTest.java  # Авторизация, валидация
│   ├── src/main/resources/
│   │   ├── application.yml           # Основная конфигурация (порт 8082)
│   │   └── data.sql                  # Предзаполнение данных (пользователи)
│   └── pom.xml
│
├── pom.xml                            # Parent POM с общими зависимостями
├── docker-compose.yml                 # (Опционально) для развёртывания
│
├── README.md                          # Основная документация
├── QUICK_START.md                     # Быстрый старт
├── ADR.md                             # Architecture Decision Records
├── TESTING_SCENARIOS.md               # Сценарии тестирования
└── IMPROVEMENTS.md                    # Список улучшений (создано в этой сессии)
```

## Основные компоненты

### 1. Eureka Server
- **Назначение:** Service Registry и Discovery
- **Порт:** 8761
- **Функции:** Регистрация микросервисов, health checks

### 2. API Gateway
- **Назначение:** Единая точка входа, маршрутизация, аутентификация
- **Порт:** 8080
- **Маршруты:**
  - `/api/user/register`, `/api/user/auth` → booking-service (публичные)
  - `/api/hotels/**`, `/api/rooms/**` → hotel-service (защищённые)
  - `/api/bookings/**` → booking-service (защищённые)
- **Фильтры:** JWT аутентификация

### 3. Hotel Service
- **Назначение:** Управление отелями, номерами, статистикой
- **Порт:** 8081
- **Ключевые функции:**
  - CRUD отелей и номеров
  - Блокировка номеров (temporary blocking)
  - Отслеживание times_booked
  - Рекомендация номеров (по возрастанию times_booked)
  - JWT валидация

### 4. Booking Service
- **Назначение:** Управление бронированиями и пользователями
- **Порт:** 8082
- **Ключевые функции:**
  - CRUD бронирований
  - SAGA Pattern с компенсацией
  - Идемпотентность через Correlation IDs
  - Retry и Circuit Breaker для вызовов Hotel Service
  - Управление пользователями
  - JWT валидация

## Ключевые паттерны и технологии

### SAGA Pattern (Distributed Transactions)
```
Booking Service                Hotel Service
     │                              │
     ├─ Create Booking (PENDING)    │
     │                              │
     ├─────── confirmAvailability ──→
     │                              │
     │ ◄─────── Success/Failure ────┤
     │                              │
     ├─ Update to CONFIRMED/CANCEL  │
     │                              │
     ◄──────── Compensation (if fail)┤
```

### Идемпотентность
- Каждое бронирование получает уникальный `bookingIdCorrelation`
- Блокировка номера использует `blockingRequestId`
- При повторе запроса возвращается существующий результат

### Load Distribution
```
Номер 1: times_booked = 0 ← Рекомендуется первым
Номер 2: times_booked = 2
Номер 3: times_booked = 5 ← Рекомендуется последним
```

## База данных

### Hotel Service (H2 In-Memory)
```sql
Tables:
- hotels (id, name, address)
- rooms (id, hotel_id, number, available, times_booked, blocked_until, blocking_request_id)
```

### Booking Service (H2 In-Memory)
```sql
Tables:
- users (id, username, password, role)
- bookings (id, user_id, room_id, start_date, end_date, status, created_at, booking_id_correlation)
```

## Тестирование

### Unit Tests
- `RoomServiceTest` - Бизнес-логика номеров
- `BookingServiceTest` - Бизнес-логика бронирований
- `UserServiceTest` - Управление пользователями

### Integration Tests
- `RoomControllerIntegrationTest` - Тестирование REST endpoints
- `BookingControllerIntegrationTest` - Тестирование REST endpoints

### Advanced Tests
- `RoomBlockingTest` - Тестирование блокировки номеров
- `BookingServiceParallelTest` - Параллельные операции
- `CompensationTest` - Тестирование компенсации
- `RoomControllerAdvancedTest` - Авторизация и распределение нагрузки
- `BookingControllerAdvancedTest` - Валидация и фильтрация

## Файлы конфигурации

### application.yml (каждый сервис)
- Spring Boot конфигурация
- Eureka регистрация
- JWT настройки
- Logging конфигурация

### application-resilience4j.yml
- Retry политики
- Circuit Breaker параметры
- Timeout настройки

### data.sql
- Предзаполнение данных для разработки
- Test data для демонстрации

## Безопасность

### JWT Token
- Secret: `mySecretKeyThatIsAtLeast256BitsLongForHS256Algorithm1234567890`
- Expiration: 3600000 ms (1 час)
- Algorithm: HS256

### Роли
- USER: Просмотр отелей, управление своими бронированиями
- ADMIN: Полный доступ ко всем ресурсам

### Endpoints Protection
- Public: `/api/user/register`, `/api/user/auth`
- Protected: все остальные (требуют JWT токен)

## Мониторинг и Логирование

### Логирование
- SLF4J + Logback
- Уровни: DEBUG (dev), INFO (prod)
- Логируются: создание, обновление, ошибки

### Healthcheck
- `/actuator/health` на каждом сервисе
- Circuit Breaker статус: `/actuator/circuitbreakers`

### H2 Console
- Hotel Service: `http://localhost:8081/h2-console`
- Booking Service: `http://localhost:8082/h2-console`

## Развёртывание

### Локальное
1. Сборка: `mvn clean install`
2. Запуск каждого сервиса в отдельном терминале
3. Проверка: http://localhost:8761 (Eureka)

### Docker
```bash
docker-compose up -d
```

### Production
- Заменить H2 на PostgreSQL/MySQL
- Настроить SSL/TLS
- Добавить логирование на centralized server
- Настроить scaling и load balancing
