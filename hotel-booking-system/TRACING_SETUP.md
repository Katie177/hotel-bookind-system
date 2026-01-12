# 🔍 Distributed Tracing Setup - Hotel Booking System

## Обзор

Проект использует **Spring Cloud Sleuth** и **Zipkin** для распределенного трейсинга запросов через микросервисы.

## Компоненты трейсинга

### 1. Spring Cloud Sleuth
- Автоматически добавляет trace ID и span ID к каждому запросу
- Пробрасывает трейсинг информацию между микросервисами
- Версия: из Spring Cloud 2024.0.0

### 2. Zipkin
- Централизованное хранилище и визуализация трейсов
- Web UI для анализа запросов
- Порт: 9411

### 3. Micrometer
- Сбор метрик производительности
- Интеграция с Zipkin

## Быстрый старт

### Шаг 1: Запустить Zipkin

```bash
# Использовать Docker Compose
docker-compose -f docker-compose-tracing.yml up -d

# Или запустить вручную
docker run -d --name zipkin-server -p 9411:9411 openzipkin/zipkin:latest
```

### Шаг 2: Запустить микросервисы

```bash
# Убедитесь, что все сервисы имеют конфигурацию трейсинга
mvn clean install
```

### Шаг 3: Открыть Zipkin UI

Перейдите на: http://localhost:9411

## Конфигурация

### application.yml (для каждого сервиса)

```yaml
spring:
  cloud:
    sleuth:
      tracing:
        engine: brave          # Использовать Brave для трейсинга
      sampler:
        probability: 1.0       # 100% трейсинга (в production использовать < 1.0)
    zipkin:
      base-url: http://localhost:9411/
      sender:
        type: web              # HTTP отправка
      enabled: true
```

### Вероятность семплирования (Sampling Probability)

- `1.0` - Отправлять 100% трейсов (для development/testing)
- `0.1` - Отправлять 10% трейсов (для production с высокой нагрузкой)
- `0.01` - Отправлять 1% трейсов (для высоконагруженных систем)

## Trace ID и Span ID

### Автоматическое добавление

Spring Cloud Sleuth автоматически добавляет информацию в логи:

```
2026-01-12T11:12:32.403+03:00 INFO [booking-service,d24e16c0b2a3a1b2,a1b2c3d4e5f6g7h8] ...
                               ^^^^^^                  ^^^^^^^^^^^^^
                               Service                 Trace ID
                                                        ^^^^^^^^^^^
                                                        Span ID
```

### Пример лога с трейсингом

```
[booking-service,d24e16c0b2a3a1b2,a1b2c3d4e5f6g7h8,false] Creating booking for user 1
```

Где:
- `booking-service` - имя сервиса
- `d24e16c0b2a3a1b2` - Trace ID (одинаков для всех сервисов в цепи вызовов)
- `a1b2c3d4e5f6g7h8` - Span ID (уникален для каждого запроса)
- `false` - флаг Sampled (отправлять ли на Zipkin)

## Использование в коде

### Получение Trace ID

```java
import org.springframework.cloud.sleuth.Tracer;

@Autowired
private Tracer tracer;

public void myMethod() {
    String traceId = tracer.currentSpan().context().traceId();
    String spanId = tracer.currentSpan().context().spanId();
    
    log.info("Processing with traceId: {}, spanId: {}", traceId, spanId);
}
```

### Создание custom span

```java
import org.springframework.cloud.sleuth.Tracer;

@Autowired
private Tracer tracer;

public void complexOperation() {
    // Текущий span
    var currentSpan = tracer.currentSpan();
    
    // Создать новый span
    var span = tracer.nextSpan().name("custom-operation")
            .tag("operation.type", "booking")
            .start();
    
    try (var ws = tracer.withSpan(span)) {
        // Ваш код здесь
        performBooking();
    } finally {
        span.end();
    }
}
```

## Zipkin UI - Основные возможности

### 1. Список трейсов
- Отображает все отправленные трейсы
- Фильтрация по сервису, времени, статусу
- Сортировка по длительности

### 2. Детали трейса
- Визуализация цепи вызовов (timeline)
- Время выполнения каждого span
- Статус (успех/ошибка)

### 3. Зависимости сервисов
- Граф зависимостей между микросервисами
- Частота вызовов
- Ошибки

### 4. Анализ производительности
- Среднее время ответа
- Распределение времени
- Top slow traces

## Примеры использования

### Анализ времени обработки запроса

1. Откройте Zipkin UI: http://localhost:9411
2. Выберите сервис в dropdown
3. Нажмите "Find Traces"
4. Кликните на трейс для деталей
5. Увидите timeline с временем каждого span

### Отслеживание ошибок

1. Выберите сервис
2. Установите фильтр: `error=true`
3. Найдите трейс с ошибкой
4. Откройте детали для анализа

### Отслеживание конкретного пользователя

Добавьте tag при создании span:

```java
span.tag("user.id", userId);
```

Затем в Zipkin UI используйте поиск по тегу.

## Оптимизация

### Для Development
```yaml
spring.cloud.sleuth.sampler.probability: 1.0
```

### Для Production
```yaml
spring.cloud.sleuth.sampler.probability: 0.1
```

### Custom sampler

```java
@Configuration
public class TracingConfig {
    @Bean
    public Sampler defaultSampler() {
        return new ProbabilityBasedSampler(0.1f);
    }
}
```

## Интеграция с логированием

### Logback конфигурация

```xml
<pattern>%d{yyyy-MM-dd HH:mm:ss} [%thread] %-5level %logger{36} [%X{traceId},%X{spanId},%X{sampled}] - %msg%n</pattern>
```

Это автоматически добавит traceId и spanId в логи.

## Troubleshooting

### Трейсы не отправляются на Zipkin

1. Проверьте, запущен ли Zipkin: `curl http://localhost:9411/api/v2/services`
2. Проверьте логи сервиса на ошибки отправки
3. Убедитесь, что `spring.cloud.zipkin.enabled=true`

### Очень медленная отправка трейсов

1. Уменьшите `sampler.probability` (например, до 0.1)
2. Проверьте сетевое соединение
3. Убедитесь, что Zipkin имеет достаточно ресурсов

### Нет данных в Zipkin UI

1. Сделайте несколько запросов к API
2. Дождитесь несколько секунд (асинхронная отправка)
3. Обновите страницу Zipkin UI (Ctrl+F5)

## Дополнительные ресурсы

- [Spring Cloud Sleuth Documentation](https://spring.io/projects/spring-cloud-sleuth)
- [Zipkin Official Site](https://zipkin.io/)
- [Brave Instrumentation](https://github.com/openzipkin/brave)

## REST API эндпоинты для Zipkin

```bash
# Получить все сервисы
GET http://localhost:9411/api/v2/services

# Получить трейсы
GET http://localhost:9411/api/v2/traces

# Получить конкретный трейс
GET http://localhost:9411/api/v2/traces/{traceId}

# Получить зависимости
GET http://localhost:9411/api/v2/dependencies
```

