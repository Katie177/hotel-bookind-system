# Hotel Booking System - Микросервисная архитектура

Полнофункциональное приложение для управления бронированием отелей, построенное на микросервисной архитектуре с использованием Spring Boot и Spring Cloud.

## 📋 Архитектура системы

### Компоненты

1. **Eureka Server** (порт 8761)
   - Сервер регистрации и динамического обнаружения сервисов
   - Позволяет микросервисам автоматически регистрироваться и находить друг друга

2. **API Gateway** (порт 8080)
   - Spring Cloud Gateway для маршрутизации запросов
   - JWT аутентификация и авторизация на входе
   - Передача токена в микросервисы
   - Маршруты:
     - `/api/hotels/**` → Hotel Service
     - `/api/rooms/**` → Hotel Service
     - `/api/bookings/**` → Booking Service
     - `/api/user/**` → Booking Service

3. **Hotel Management Service** (порт 8081)
   - Управление отелями и номерами
   - CRUD операции
   - Проверка доступности номеров
   - Блокировка номеров (temporary blocking)
   - Отслеживание статистики бронирований (times_booked)

4. **Booking Service** (порт 8082)
   - Управление бронированиями
   - Регистрация и аутентификация пользователей
   - Двухфазная согласованность с Hotel Service
   - Компенсирующие транзакции при ошибках
   - Retry logic с exponential backoff
   - Идемпотентность операций

## 🗄️ Базы данных

Каждый сервис использует in-memory базу данных H2:

### Hotel Service
```sql
-- Hotels
CREATE TABLE hotels (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(255) NOT NULL,
    address VARCHAR(255) NOT NULL
);

-- Rooms
CREATE TABLE rooms (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    hotel_id BIGINT NOT NULL,
    number VARCHAR(50) NOT NULL,
    available BOOLEAN DEFAULT TRUE,
    times_booked BIGINT DEFAULT 0,
    blocked_until DATE,
    blocking_request_id VARCHAR(255),
    FOREIGN KEY (hotel_id) REFERENCES hotels(id)
);
```

### Booking Service
```sql
-- Users
CREATE TABLE users (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(255) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    role VARCHAR(50) NOT NULL
);

-- Bookings
CREATE TABLE bookings (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    room_id BIGINT NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMP NOT NULL,
    booking_id_correlation VARCHAR(255) NOT NULL UNIQUE
);
```

## 🔐 Безопасность

### JWT Аутентификация
- Срок действия токена: 1 час (3600000 мс)
- Secret key: `mySecretKeyThatIsAtLeast256BitsLongForHS256Algorithm1234567890`
- Алгоритм: HS256

### Роли
- **USER**: Просмотр отелей, создание и управление своими бронированиями
- **ADMIN**: CRUD операции со всеми ресурсами, управление пользователями

## 📡 REST API Endpoints

### Authentication (Public)
```
POST /api/user/register
  - Регистрация нового пользователя
  - Request: {"username": "user", "password": "pass"}
  - Response: {"token": "jwt_token"}

POST /api/user/auth
  - Аутентификация пользователя
  - Request: {"username": "user", "password": "pass"}
  - Response: {"token": "jwt_token"}
```

### Users (Admin)
```
POST /api/user
  - Создать пользователя
  - Request: {"username": "user", "password": "pass", "role": "USER"}

GET /api/user
  - Получить всех пользователей

GET /api/user/{id}
  - Получить пользователя по ID

PATCH /api/user/{id}
  - Обновить пользователя
  - Request: {"username": "new_user", "role": "ADMIN"}

DELETE /api/user/{id}
  - Удалить пользователя
```

### Hotels (User/Admin)
```
GET /api/hotels
  - Получить все отели

GET /api/hotels/{id}
  - Получить отель по ID

POST /api/hotels (Admin)
  - Создать отель
  - Request: {"name": "Hotel Name", "address": "Address"}

PUT /api/hotels/{id} (Admin)
  - Обновить отель

DELETE /api/hotels/{id} (Admin)
  - Удалить отель
```

### Rooms (User/Admin)
```
GET /api/rooms
  - Получить все доступные номера

GET /api/rooms/{id}
  - Получить номер по ID

GET /api/rooms/recommend
  - Получить рекомендованные номера (отсортированные по times_booked)

POST /api/rooms (Admin)
  - Создать номер
  - Request: {"hotelId": 1, "number": "101", "available": true}

PUT /api/rooms/{id} (Admin)
  - Обновить номер

DELETE /api/rooms/{id} (Admin)
  - Удалить номер

POST /api/rooms/{id}/confirm-availability (Internal)
  - Подтвердить доступность номера
  - Params: requestId, endDate

POST /api/rooms/{id}/release (Internal)
  - Освободить блокировку номера (компенсация)
  - Params: requestId
```

### Bookings (User)
```
POST /api/bookings
  - Создать бронирование
  - Request: {
      "roomId": 1,
      "startDate": "2024-01-15",
      "endDate": "2024-01-20",
      "autoSelect": false
    }

GET /api/bookings
  - Получить мои бронирования

GET /api/bookings/{id}
  - Получить бронирование по ID

DELETE /api/bookings/{id}
  - Отменить бронирование
```

## 🔄 Процесс бронирования (Distributed Transaction)

### Успешное бронирование
1. Пользователь отправляет запрос на создание бронирования
2. Booking Service создает бронирование в статусе **PENDING**
3. Booking Service отправляет запрос к Hotel Service для подтверждения доступности
4. Hotel Service проверяет доступность и блокирует номер (temporary blocking)
5. Hotel Service возвращает успех
6. Booking Service обновляет статус на **CONFIRMED**
7. Возвращается подтвержденное бронирование

### Неудачное бронирование (Compensation)
1. Пользователь отправляет запрос на создание бронирования
2. Booking Service создает бронирование в статусе **PENDING**
3. Booking Service отправляет запрос к Hotel Service
4. Hotel Service возвращает ошибку (номер занят или недоступен)
5. **Компенсация**: Booking Service обновляет статус на **CANCELLED**
6. Возвращается ошибка пользователю

### Таймаут / Сбой сервиса
1. Booking Service создает бронирование в статусе **PENDING**
2. Booking Service отправляет запрос к Hotel Service (с retry: 3 попытки, exponential backoff)
3. После исчерпания попыток - **Компенсация**
4. Booking Service обновляет статус на **CANCELLED**
5. Booking Service отправляет запрос на освобождение блокировки (если была установлена)

## 🔑 Идемпотентность

Все операции содержат уникальные идентификаторы для идемпотентности:
- **bookingIdCorrelation**: уникальный ID для каждого бронирования
- **blockingRequestId**: ID запроса, заблокировавшего номер

При повторном получении запроса с тем же ID:
- Номер уже заблокирован → возвращается успех
- Бронирование уже отменено → возвращается успех
- Блокировка уже снята → возвращается успех

## 📊 Загрузка номеров

Умное распределение номеров:
- Каждый номер отслеживает количество бронирований (`times_booked`)
- При запросе рекомендованных номеров они отсортированы по возрастанию `times_booked`
- При равенстве - сортировка по ID номера
- Это обеспечивает равномерную нагрузку на номера

## 🚀 Запуск приложения

### Предварительные требования
- Java 17+
- Maven 3.8+
- Docker (опционально для containerization)

### Сборка
```bash
cd hotel-booking-system
mvn clean install
```

### Запуск

#### 1. Eureka Server
```bash
cd eureka-server
mvn spring-boot:run
```
Доступен на: http://localhost:8761

#### 2. Hotel Service
```bash
cd hotel-service
mvn spring-boot:run
```
Доступен на: http://localhost:8081
Swagger UI: http://localhost:8081/swagger-ui.html

#### 3. Booking Service
```bash
cd booking-service
mvn spring-boot:run
```
Доступен на: http://localhost:8082
Swagger UI: http://localhost:8082/swagger-ui.html

#### 4. API Gateway
```bash
cd api-gateway
mvn spring-boot:run
```
Доступен на: http://localhost:8080

## 📝 Пример использования

### 1. Регистрация
```bash
curl -X POST http://localhost:8080/api/user/register \
  -H "Content-Type: application/json" \
  -d '{"username": "john", "password": "password123"}'

# Response: {"token": "eyJhbGc..."}
```

### 2. Просмотр отелей
```bash
curl -X GET http://localhost:8080/api/hotels \
  -H "Authorization: Bearer eyJhbGc..."
```

### 3. Создание бронирования
```bash
curl -X POST http://localhost:8080/api/bookings \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer eyJhbGc..." \
  -d '{
    "roomId": 1,
    "startDate": "2024-01-15",
    "endDate": "2024-01-20",
    "autoSelect": false
  }'
```

## 🧪 Тестирование

### Unit Tests
```bash
mvn test
```

### Integration Tests
```bash
mvn verify
```

## 📚 Технологический стек

- **Spring Boot 3.5.1**
- **Spring Cloud 2024.0.4**
  - Spring Cloud Gateway
  - Spring Cloud Netflix Eureka
  - Spring Cloud Load Balancer
- **Spring Security + JWT (JJWT)**
- **Spring Data JPA + H2**
- **MapStruct** для маппинга DTO
- **Lombok** для减少boilerplate кода
- **SpringDoc OpenAPI** для Swagger/OpenAPI документации
- **Spring Retry** для retry logic

## 🔍 Логирование

Все операции логируются с использованием:
- SLF4J + Logback
- Correlation ID для трассировки операций
- Разные уровни логирования (DEBUG, INFO, WARN, ERROR)

## 📖 Swagger/OpenAPI документация

- Hotel Service: http://localhost:8081/swagger-ui.html
- Booking Service: http://localhost:8082/swagger-ui.html

## ⚠️ Потокобезопасность

- Все операции в БД выполняются в транзакциях (@Transactional)
- В памяти нет общих потокоопасных объектов
- Spring Security обеспечивает потокобезопасность контекста
- Retry logic предотвращает гонки данных

## 📝 Лицензия

MIT
