# API примеры использования

## Базовый URL
```
http://localhost:8080
```

## 1. Регистрация пользователя

### Request
```bash
curl -X POST http://localhost:8080/api/user/register \
  -H "Content-Type: application/json" \
  -d '{
    "username": "john_doe",
    "password": "SecurePassword123"
  }'
```

### Response (201 Created)
```json
{
  "token": "eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiJqb2huX2RvZSIsInJvbGUiOiJVU0VSIiwiaWF0IjoxNjk0OTM2MDAwLCJleHAiOjE2OTQ5Mzk2MDB9.signature"
}
```

---

## 2. Аутентификация пользователя

### Request
```bash
curl -X POST http://localhost:8080/api/user/auth \
  -H "Content-Type: application/json" \
  -d '{
    "username": "john_doe",
    "password": "SecurePassword123"
  }'
```

### Response (200 OK)
```json
{
  "token": "eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiJqb2huX2RvZSIsInJvbGUiOiJVU0VSIiwiaWF0IjoxNjk0OTM2MDAwLCJleHAiOjE2OTQ5Mzk2MDB9.signature"
}
```

---

## 3. Создание отеля (ADMIN)

### Request
```bash
curl -X POST http://localhost:8080/api/hotels \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer <JWT_TOKEN>" \
  -d '{
    "name": "Grand Hotel Prague",
    "address": "123 Main Street, Prague, Czech Republic"
  }'
```

### Response (201 Created)
```json
{
  "id": 1,
  "name": "Grand Hotel Prague",
  "address": "123 Main Street, Prague, Czech Republic"
}
```

---

## 4. Получение всех отелей

### Request
```bash
curl -X GET http://localhost:8080/api/hotels \
  -H "Authorization: Bearer <JWT_TOKEN>"
```

### Response (200 OK)
```json
[
  {
    "id": 1,
    "name": "Grand Hotel Prague",
    "address": "123 Main Street, Prague, Czech Republic"
  },
  {
    "id": 2,
    "name": "Elegant Hotel Vienna",
    "address": "456 Ringstrasse, Vienna, Austria"
  }
]
```

---

## 5. Создание номера (ADMIN)

### Request
```bash
curl -X POST http://localhost:8080/api/rooms \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer <JWT_TOKEN>" \
  -d '{
    "hotelId": 1,
    "number": "101",
    "available": true
  }'
```

### Response (201 Created)
```json
{
  "id": 1,
  "hotelId": 1,
  "number": "101",
  "available": true,
  "timesBooked": 0
}
```

---

## 6. Получение всех доступных номеров

### Request
```bash
curl -X GET http://localhost:8080/api/rooms \
  -H "Authorization: Bearer <JWT_TOKEN>"
```

### Response (200 OK)
```json
[
  {
    "id": 1,
    "hotelId": 1,
    "number": "101",
    "available": true,
    "timesBooked": 3
  },
  {
    "id": 2,
    "hotelId": 1,
    "number": "102",
    "available": true,
    "timesBooked": 1
  }
]
```

---

## 7. Получение рекомендованных номеров (сортировано по load balancing)

### Request
```bash
curl -X GET http://localhost:8080/api/rooms/recommend \
  -H "Authorization: Bearer <JWT_TOKEN>"
```

### Response (200 OK)
```json
[
  {
    "id": 2,
    "hotelId": 1,
    "number": "102",
    "available": true,
    "timesBooked": 1
  },
  {
    "id": 1,
    "hotelId": 1,
    "number": "101",
    "available": true,
    "timesBooked": 3
  }
]
```

---

## 8. Создание бронирования (успешное)

### Request
```bash
curl -X POST http://localhost:8080/api/bookings \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer <JWT_TOKEN>" \
  -d '{
    "roomId": 1,
    "startDate": "2024-01-15",
    "endDate": "2024-01-20",
    "autoSelect": false
  }'
```

### Response (201 Created)
```json
{
  "id": 1,
  "userId": 1,
  "roomId": 1,
  "startDate": "2024-01-15",
  "endDate": "2024-01-20",
  "status": "CONFIRMED",
  "createdAt": "2024-01-10T14:30:00"
}
```

---

## 9. Создание бронирования (номер уже занят)

### Request
```bash
curl -X POST http://localhost:8080/api/bookings \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer <JWT_TOKEN>" \
  -d '{
    "roomId": 1,
    "startDate": "2024-01-15",
    "endDate": "2024-01-20",
    "autoSelect": false
  }'
```

### Response (409 Conflict)
```json
{
  "error": "Room not available for the requested dates"
}
```

---

## 10. Получение моих бронирований

### Request
```bash
curl -X GET http://localhost:8080/api/bookings \
  -H "Authorization: Bearer <JWT_TOKEN>"
```

### Response (200 OK)
```json
[
  {
    "id": 1,
    "userId": 1,
    "roomId": 1,
    "startDate": "2024-01-15",
    "endDate": "2024-01-20",
    "status": "CONFIRMED",
    "createdAt": "2024-01-10T14:30:00"
  }
]
```

---

## 11. Получение конкретного бронирования

### Request
```bash
curl -X GET http://localhost:8080/api/bookings/1 \
  -H "Authorization: Bearer <JWT_TOKEN>"
```

### Response (200 OK)
```json
{
  "id": 1,
  "userId": 1,
  "roomId": 1,
  "startDate": "2024-01-15",
  "endDate": "2024-01-20",
  "status": "CONFIRMED",
  "createdAt": "2024-01-10T14:30:00"
}
```

---

## 12. Отмена бронирования

### Request
```bash
curl -X DELETE http://localhost:8080/api/bookings/1 \
  -H "Authorization: Bearer <JWT_TOKEN>"
```

### Response (204 No Content)
```
(пусто)
```

---

## 13. Создание пользователя (ADMIN)

### Request
```bash
curl -X POST http://localhost:8080/api/user \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer <ADMIN_TOKEN>" \
  -d '{
    "username": "jane_admin",
    "password": "AdminPassword123",
    "role": "ADMIN"
  }'
```

### Response (201 Created)
```json
{
  "id": 2,
  "username": "jane_admin",
  "role": "ADMIN"
}
```

---

## 14. Получение всех пользователей (ADMIN)

### Request
```bash
curl -X GET http://localhost:8080/api/user \
  -H "Authorization: Bearer <ADMIN_TOKEN>"
```

### Response (200 OK)
```json
[
  {
    "id": 1,
    "username": "john_doe",
    "role": "USER"
  },
  {
    "id": 2,
    "username": "jane_admin",
    "role": "ADMIN"
  }
]
```

---

## 15. Обновление пользователя (ADMIN)

### Request
```bash
curl -X PATCH http://localhost:8080/api/user/1 \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer <ADMIN_TOKEN>" \
  -d '{
    "username": "john_updated",
    "role": "ADMIN"
  }'
```

### Response (200 OK)
```json
{
  "id": 1,
  "username": "john_updated",
  "role": "ADMIN"
}
```

---

## 16. Удаление пользователя (ADMIN)

### Request
```bash
curl -X DELETE http://localhost:8080/api/user/1 \
  -H "Authorization: Bearer <ADMIN_TOKEN>"
```

### Response (204 No Content)
```
(пусто)
```

---

## Ошибки и коды ответов

| Код | Описание |
|-----|----------|
| 200 | OK - Успешный запрос |
| 201 | Created - Ресурс создан |
| 204 | No Content - Успешная операция без ответа |
| 400 | Bad Request - Неверные параметры |
| 401 | Unauthorized - Требуется аутентификация |
| 403 | Forbidden - Недостаточно прав доступа |
| 404 | Not Found - Ресурс не найден |
| 409 | Conflict - Конфликт (например, номер уже занят) |
| 500 | Internal Server Error - Ошибка сервера |

---

## Типичный сценарий использования

### 1. Регистрация
```bash
TOKEN=$(curl -s -X POST http://localhost:8080/api/user/register \
  -H "Content-Type: application/json" \
  -d '{"username": "user1", "password": "pass123"}' | jq -r '.token')
```

### 2. Просмотр отелей
```bash
curl -s http://localhost:8080/api/hotels \
  -H "Authorization: Bearer $TOKEN" | jq
```

### 3. Просмотр номеров с рекомендациями
```bash
curl -s http://localhost:8080/api/rooms/recommend \
  -H "Authorization: Bearer $TOKEN" | jq
```

### 4. Бронирование номера
```bash
curl -s -X POST http://localhost:8080/api/bookings \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer $TOKEN" \
  -d '{
    "roomId": 1,
    "startDate": "2024-01-15",
    "endDate": "2024-01-20",
    "autoSelect": false
  }' | jq
```

### 5. Просмотр моих бронирований
```bash
curl -s http://localhost:8080/api/bookings \
  -H "Authorization: Bearer $TOKEN" | jq
```
