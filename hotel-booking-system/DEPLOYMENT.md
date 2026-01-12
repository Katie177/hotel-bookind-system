# Deployment Guide - Hotel Booking System

## Локальное развертывание

### Требования
- Java 17+
- Maven 3.8+
- Git

### Шаги установки

#### 1. Клонирование проекта
```bash
git clone <repository-url>
cd hotel-booking-system
```

#### 2. Сборка проекта
```bash
mvn clean install -DskipTests
```

Для запуска с тестами:
```bash
mvn clean install
```

#### 3. Запуск сервисов

Откройте 4 терминала и запустите в каждом:

**Терминал 1 - Eureka Server**
```bash
cd eureka-server
mvn spring-boot:run
# Доступен на http://localhost:8761
```

**Терминал 2 - Hotel Service**
```bash
cd hotel-service
mvn spring-boot:run
# Доступен на http://localhost:8081
# Swagger: http://localhost:8081/swagger-ui.html
```

**Терминал 3 - Booking Service**
```bash
cd booking-service
mvn spring-boot:run
# Доступен на http://localhost:8082
# Swagger: http://localhost:8082/swagger-ui.html
```

**Терминал 4 - API Gateway**
```bash
cd api-gateway
mvn spring-boot:run
# Доступен на http://localhost:8080
```

#### 4. Проверка статуса

Проверьте что все сервисы зарегистрированы в Eureka:
```bash
curl http://localhost:8761/eureka/apps
```

---

## Docker развертывание

### Требования
- Docker 20.10+
- Docker Compose 1.29+

### Шаги установки

#### 1. Сборка образов
```bash
# Сборка всех модулей
mvn clean package -DskipTests

# Создание Docker образов
docker-compose build
```

#### 2. Запуск контейнеров
```bash
docker-compose up -d
```

#### 3. Проверка статуса контейнеров
```bash
docker-compose ps
```

#### 4. Просмотр логов
```bash
# Все логи
docker-compose logs -f

# Логи конкретного сервиса
docker-compose logs -f eureka-server
docker-compose logs -f hotel-service
docker-compose logs -f booking-service
docker-compose logs -f api-gateway
```

#### 5. Остановка контейнеров
```bash
docker-compose down

# С удалением volumes
docker-compose down -v
```

---

## Kubernetes развертывание

### Требования
- Kubernetes кластер (Minikube, Docker Desktop K8s, или облачный)
- kubectl 1.20+
- Docker images загруженные в реестр

### Шаги установки

#### 1. Создание namespace
```bash
kubectl create namespace hotel-booking
```

#### 2. Создание ConfigMap для JWT secret
```bash
kubectl create configmap jwt-config \
  --from-literal=jwt.secret=mySecretKeyThatIsAtLeast256BitsLongForHS256Algorithm1234567890 \
  -n hotel-booking
```

#### 3. Развертывание сервисов

**Eureka Server**
```yaml
apiVersion: apps/v1
kind: Deployment
metadata:
  name: eureka-server
  namespace: hotel-booking
spec:
  replicas: 1
  selector:
    matchLabels:
      app: eureka-server
  template:
    metadata:
      labels:
        app: eureka-server
    spec:
      containers:
      - name: eureka-server
        image: hotel-booking/eureka-server:1.0.0
        ports:
        - containerPort: 8761
        resources:
          requests:
            memory: "256Mi"
            cpu: "250m"
          limits:
            memory: "512Mi"
            cpu: "500m"
---
apiVersion: v1
kind: Service
metadata:
  name: eureka-server
  namespace: hotel-booking
spec:
  type: ClusterIP
  selector:
    app: eureka-server
  ports:
  - protocol: TCP
    port: 8761
    targetPort: 8761
```

**Hotel Service**
```yaml
apiVersion: apps/v1
kind: Deployment
metadata:
  name: hotel-service
  namespace: hotel-booking
spec:
  replicas: 2
  selector:
    matchLabels:
      app: hotel-service
  template:
    metadata:
      labels:
        app: hotel-service
    spec:
      containers:
      - name: hotel-service
        image: hotel-booking/hotel-service:1.0.0
        ports:
        - containerPort: 8081
        env:
        - name: EUREKA_CLIENT_SERVICEURL_DEFAULTZONE
          value: http://eureka-server:8761/eureka/
        resources:
          requests:
            memory: "512Mi"
            cpu: "500m"
          limits:
            memory: "1Gi"
            cpu: "1000m"
        livenessProbe:
          httpGet:
            path: /actuator/health
            port: 8081
          initialDelaySeconds: 30
          periodSeconds: 10
        readinessProbe:
          httpGet:
            path: /actuator/health
            port: 8081
          initialDelaySeconds: 20
          periodSeconds: 5
---
apiVersion: v1
kind: Service
metadata:
  name: hotel-service
  namespace: hotel-booking
spec:
  type: ClusterIP
  selector:
    app: hotel-service
  ports:
  - protocol: TCP
    port: 8081
    targetPort: 8081
```

**Booking Service** (аналогично Hotel Service)

**API Gateway**
```yaml
apiVersion: apps/v1
kind: Deployment
metadata:
  name: api-gateway
  namespace: hotel-booking
spec:
  replicas: 2
  selector:
    matchLabels:
      app: api-gateway
  template:
    metadata:
      labels:
        app: api-gateway
    spec:
      containers:
      - name: api-gateway
        image: hotel-booking/api-gateway:1.0.0
        ports:
        - containerPort: 8080
        env:
        - name: EUREKA_CLIENT_SERVICEURL_DEFAULTZONE
          value: http://eureka-server:8761/eureka/
        resources:
          requests:
            memory: "512Mi"
            cpu: "500m"
          limits:
            memory: "1Gi"
            cpu: "1000m"
---
apiVersion: v1
kind: Service
metadata:
  name: api-gateway
  namespace: hotel-booking
spec:
  type: LoadBalancer
  selector:
    app: api-gateway
  ports:
  - protocol: TCP
    port: 8080
    targetPort: 8080
```

#### 4. Применение конфигурации
```bash
kubectl apply -f eureka-server.yaml
kubectl apply -f hotel-service.yaml
kubectl apply -f booking-service.yaml
kubectl apply -f api-gateway.yaml
```

#### 5. Мониторинг развертывания
```bash
# Проверка статуса подов
kubectl get pods -n hotel-booking

# Просмотр логов
kubectl logs -n hotel-booking -l app=eureka-server -f

# Описание пода
kubectl describe pod <pod-name> -n hotel-booking
```

#### 6. Доступ к приложению
```bash
# Получить IP адрес LoadBalancer
kubectl get svc -n hotel-booking api-gateway

# Доступ к приложению
curl http://<EXTERNAL-IP>:8080/api/hotels
```

---

## Production рекомендации

### 1. Безопасность
- Использовать Kubernetes Secrets для хранения JWT secret
- Включить TLS/HTTPS для всех коммуникаций
- Использовать Network Policies для ограничения трафика между подами
- Регулярно обновлять зависимости

### 2. Мониторинг и логирование
```bash
# Установка Prometheus и Grafana
helm repo add prometheus-community https://prometheus-community.github.io/helm-charts
helm install prometheus prometheus-community/kube-prometheus-stack

# Установка ELK Stack для логирования
helm repo add elastic https://helm.elastic.co
helm install elasticsearch elastic/elasticsearch
helm install kibana elastic/kibana
helm install filebeat elastic/filebeat
```

### 3. Масштабирование
```bash
# Horizontal Pod Autoscaler
kubectl autoscale deployment hotel-service --min=2 --max=10 -n hotel-booking
kubectl autoscale deployment booking-service --min=2 --max=10 -n hotel-booking
kubectl autoscale deployment api-gateway --min=2 --max=10 -n hotel-booking
```

### 4. Резервное копирование
```bash
# Регулярное резервное копирование конфигурации
kubectl get all -n hotel-booking -o yaml > backup.yaml

# Резервное копирование Eureka данных
kubectl exec <eureka-pod> -n hotel-booking -- \
  mysqldump -u root -p > eureka-backup.sql
```

### 5. CI/CD Pipeline

**GitLab CI example** (.gitlab-ci.yml):
```yaml
stages:
  - build
  - test
  - docker
  - deploy

build:
  stage: build
  script:
    - mvn clean package -DskipTests

test:
  stage: test
  script:
    - mvn test

docker:
  stage: docker
  script:
    - docker build -t registry.example.com/hotel-booking/eureka-server:$CI_COMMIT_SHA .
    - docker push registry.example.com/hotel-booking/eureka-server:$CI_COMMIT_SHA

deploy:
  stage: deploy
  script:
    - kubectl set image deployment/eureka-server eureka-server=registry.example.com/hotel-booking/eureka-server:$CI_COMMIT_SHA
```

---

## Troubleshooting

### Сервис не регистрируется в Eureka
```bash
# Проверить логи сервиса
docker logs <service-name>

# Проверить подключение к Eureka
curl http://eureka-server:8761/eureka/apps
```

### Таймауты между сервисами
```bash
# Увеличить timeout в application.yml
spring:
  cloud:
    gateway:
      routes:
        - id: hotel-service
          uri: lb://hotel-service
          predicates:
            - Path=/api/hotels/**
          metadata:
            response-timeout: 30000
            connect-timeout: 10000
```

### H2 база данных потеряла данные
- H2 in-memory база теряет данные при перезагрузке контейнера
- Для production используйте PostgreSQL или MySQL
- Добавьте инициализацию данных через data.sql

---

## Масштабирование для Production

1. **Внешняя БД**: PostgreSQL или MySQL вместо H2
2. **Кеширование**: Redis для сессий и кеша
3. **Message Queue**: RabbitMQ или Kafka для асинхронного взаимодействия
4. **API Rate Limiting**: Implementing rate limiting на Gateway
5. **Service Mesh**: Istio для advanced traffic management
6. **Observability**: Prometheus + Grafana + Jaeger для трассировки
