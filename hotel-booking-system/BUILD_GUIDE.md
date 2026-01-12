# Hotel Booking System - Build Guide

## 🚀 Quick Start

### Option 1: Full Deployment (Recommended)
```bash
cd hotel-booking-system
./DEPLOY.sh full-deploy
```
Это сделает:
1. ✅ Сборка всех модулей
2. ✅ Построение Docker образов
3. ✅ Запуск всех сервисов
4. ✅ Проверка развертывания

---

## 📦 Build Commands

### Maven (Root POM)

#### Быстрая сборка (без тестов)
```bash
cd hotel-booking-system
mvn clean package -DskipTests -q -Dspring.cloud.compatibility-verifier.enabled=false
```

#### Полная сборка (с тестами)
```bash
cd hotel-booking-system
mvn clean package -q -Dspring.cloud.compatibility-verifier.enabled=false
```

#### Компиляция только
```bash
cd hotel-booking-system
mvn clean compile -q -Dspring.cloud.compatibility-verifier.enabled=false
```

#### Запуск тестов
```bash
cd hotel-booking-system
mvn test -q -Dspring.cloud.compatibility-verifier.enabled=false
```

### Using Build Scripts

#### Fast build (skip tests)
```bash
cd hotel-booking-system
./BUILD.sh fast
```

#### Full build (run tests)
```bash
cd hotel-booking-system
./BUILD.sh full
```

#### Build + Docker images
```bash
cd hotel-booking-system
./BUILD.sh docker
```

#### Compile only
```bash
cd hotel-booking-system
./BUILD.sh compile
```

#### Run tests
```bash
cd hotel-booking-system
./BUILD.sh test
```

---

## 🐳 Docker Deployment

### Build Docker Images
```bash
cd hotel-booking-system
docker compose build
```

### Start Services
```bash
cd hotel-booking-system
docker compose up -d
```

### Check Status
```bash
cd hotel-booking-system
docker compose ps
```

### View Logs
```bash
# All services
docker compose logs -f

# Specific service
docker compose logs -f api-gateway
docker compose logs -f booking-service
docker compose logs -f hotel-service
docker compose logs -f eureka-server
```

### Stop Services
```bash
cd hotel-booking-system
docker compose down
```

### Remove Volumes (Clear Data)
```bash
cd hotel-booking-system
docker compose down -v
```

---

## 📋 Using DEPLOY.sh Script

```bash
cd hotel-booking-system

# Full deployment
./DEPLOY.sh full-deploy

# Just build JAR files
./DEPLOY.sh build

# Build + Docker images
./DEPLOY.sh docker

# Start services
./DEPLOY.sh start

# Stop services
./DEPLOY.sh stop

# Restart services
./DEPLOY.sh restart

# View status
./DEPLOY.sh status

# View logs
./DEPLOY.sh logs                 # All services
./DEPLOY.sh logs api-gateway     # Specific service

# Clean everything
./DEPLOY.sh clean

# Help
./DEPLOY.sh help
```

---

## 🏗️ Build Structure

```
hotel-booking-system/
├── pom.xml                     (Root POM - manages all modules)
├── BUILD.sh                    (Build script)
├── DEPLOY.sh                   (Deploy script)
├── docker-compose.yml          (Docker orchestration)
│
├── eureka-server/
│   ├── pom.xml
│   ├── src/
│   └── target/eureka-server-1.0.0.jar
│
├── api-gateway/
│   ├── pom.xml
│   ├── src/
│   └── target/api-gateway-1.0.0.jar
│
├── booking-service/
│   ├── pom.xml
│   ├── src/
│   └── target/booking-service-1.0.0.jar
│
└── hotel-service/
    ├── pom.xml
    ├── src/
    └── target/hotel-service-1.0.0.jar
```

---

## 📊 Maven Build Profiles

### Fast Profile (skip tests)
```bash
mvn clean package -Pfast -q
```

### Full Profile (run all tests)
```bash
mvn clean package -Pfull -q
```

### Docker Profile (skip tests + optimize for Docker)
```bash
mvn clean package -Pdocker -q
```

---

## 🔧 Build Troubleshooting

### Clean Build
```bash
cd hotel-booking-system
mvn clean
```

### Update Dependencies
```bash
cd hotel-booking-system
mvn dependency:resolve
```

### Rebuild Single Module
```bash
cd hotel-booking-system/booking-service
mvn clean package
```

### Force Rebuild
```bash
cd hotel-booking-system
mvn clean package -U
```

---

## 📈 Build Times

**First Build (no cache):**
- Full build with tests: ~2-3 minutes
- Fast build (skip tests): ~30-45 seconds

**Incremental Build:**
- With changes: ~15-30 seconds
- No changes: ~5-10 seconds

---

## ✅ Verify Build

### Check JAR Files
```bash
cd hotel-booking-system
ls -la */target/*.jar
```

Expected output:
```
eureka-server/target/eureka-server-1.0.0.jar
api-gateway/target/api-gateway-1.0.0.jar
booking-service/target/booking-service-1.0.0.jar
hotel-service/target/hotel-service-1.0.0.jar
```

### Check Docker Images
```bash
docker images | grep hotel-booking
```

Expected output:
```
hotel-booking-system-eureka-server       latest
hotel-booking-system-api-gateway         latest
hotel-booking-system-booking-service     latest
hotel-booking-system-hotel-service       latest
```

---

## 🌐 Access Points After Deployment

```
API Gateway:         http://localhost:8080
Eureka Dashboard:    http://localhost:8761
Booking Service:     http://localhost:8082
Hotel Service:       http://localhost:8081
```

---

## 📝 Example: Complete Workflow

```bash
# 1. Clone/navigate to project
cd hotel-booking-system

# 2. Full deployment
./DEPLOY.sh full-deploy

# 3. Check status
./DEPLOY.sh status

# 4. View logs (in another terminal)
./DEPLOY.sh logs

# 5. Test API (in another terminal)
curl -X POST http://localhost:8080/api/user/register \
  -H 'Content-Type: application/json' \
  -d '{"username": "user1", "password": "pass123"}'

# 6. Stop when done
./DEPLOY.sh stop
```

---

## 🎯 One-Command Build & Deploy

```bash
# Navigate to project
cd hotel-booking-system

# Execute full deployment
./DEPLOY.sh full-deploy

# Done! Services are running
```

---

## 💡 Tips

1. **Use fast build during development:**
   ```bash
   ./BUILD.sh fast
   ```

2. **Use full build before committing:**
   ```bash
   ./BUILD.sh full
   ```

3. **Rebuild single module:**
   ```bash
   cd booking-service && mvn clean package
   ```

4. **Skip Eureka registration checks:**
   ```bash
   mvn clean package -Dspring.cloud.compatibility-verifier.enabled=false
   ```

5. **View real-time logs:**
   ```bash
   ./DEPLOY.sh logs
   ```

---

**Last Updated:** January 11, 2026
**Version:** 1.0.0
