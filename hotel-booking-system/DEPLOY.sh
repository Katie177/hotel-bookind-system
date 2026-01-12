#!/bin/bash

# Colors
GREEN='\033[0;32m'
BLUE='\033[0;34m'
YELLOW='\033[1;33m'
RED='\033[0;31m'
NC='\033[0m'

echo -e "${BLUE}╔════════════════════════════════════════════════════════════╗${NC}"
echo -e "${BLUE}║    Hotel Booking System - Build & Deploy Script           ║${NC}"
echo -e "${BLUE}╚════════════════════════════════════════════════════════════╝${NC}"
echo ""

COMMAND="${1:-help}"

case $COMMAND in
  build)
    echo -e "${YELLOW}[1/1] Building all modules...${NC}"
    cd "$(dirname "$0")"
    mvn clean package -DskipTests -q -Dspring.cloud.compatibility-verifier.enabled=false
    if [ $? -eq 0 ]; then
      echo -e "${GREEN}✅ Build successful${NC}"
    else
      echo -e "${RED}❌ Build failed${NC}"
      exit 1
    fi
    ;;
  
  docker)
    echo -e "${YELLOW}[1/2] Building all modules...${NC}"
    cd "$(dirname "$0")"
    mvn clean package -DskipTests -q -Dspring.cloud.compatibility-verifier.enabled=false
    if [ $? -ne 0 ]; then
      echo -e "${RED}❌ Build failed${NC}"
      exit 1
    fi
    echo -e "${GREEN}✅ Build successful${NC}"
    echo ""
    
    echo -e "${YELLOW}[2/2] Building Docker images...${NC}"
    docker compose build
    if [ $? -eq 0 ]; then
      echo -e "${GREEN}✅ Docker images built${NC}"
    else
      echo -e "${RED}❌ Docker build failed${NC}"
      exit 1
    fi
    ;;
  
  start)
    echo -e "${YELLOW}Starting services...${NC}"
    cd "$(dirname "$0")"
    docker compose up -d
    echo ""
    sleep 5
    echo -e "${YELLOW}Waiting for services to initialize...${NC}"
    sleep 25
    docker compose ps
    echo ""
    echo -e "${GREEN}✅ Services started${NC}"
    echo -e "${GREEN}API Gateway: http://localhost:8080${NC}"
    echo -e "${GREEN}Eureka Dashboard: http://localhost:8761${NC}"
    ;;
  
  stop)
    echo -e "${YELLOW}Stopping services...${NC}"
    cd "$(dirname "$0")"
    docker compose down
    echo -e "${GREEN}✅ Services stopped${NC}"
    ;;
  
  restart)
    echo -e "${YELLOW}Restarting services...${NC}"
    cd "$(dirname "$0")"
    docker compose restart
    sleep 10
    echo -e "${GREEN}✅ Services restarted${NC}"
    ;;
  
  logs)
    SERVICE="${2:-all}"
    cd "$(dirname "$0")"
    if [ "$SERVICE" = "all" ]; then
      docker compose logs -f
    else
      docker compose logs -f $SERVICE
    fi
    ;;
  
  status)
    echo -e "${BLUE}Service Status:${NC}"
    cd "$(dirname "$0")"
    docker compose ps
    ;;
  
  clean)
    echo -e "${YELLOW}Cleaning up...${NC}"
    cd "$(dirname "$0")"
    echo "  Removing containers..."
    docker compose down -v
    echo "  Removing Maven artifacts..."
    mvn clean -q
    echo -e "${GREEN}✅ Cleanup complete${NC}"
    ;;
  
  full-deploy)
    echo -e "${BLUE}Full deployment cycle:${NC}"
    echo ""
    
    # Build
    echo -e "${YELLOW}[1/4] Building modules...${NC}"
    cd "$(dirname "$0")"
    mvn clean package -DskipTests -q -Dspring.cloud.compatibility-verifier.enabled=false
    if [ $? -ne 0 ]; then
      echo -e "${RED}❌ Build failed${NC}"
      exit 1
    fi
    echo -e "${GREEN}✅ Build complete${NC}"
    echo ""
    
    # Docker build
    echo -e "${YELLOW}[2/4] Building Docker images...${NC}"
    docker compose build
    if [ $? -ne 0 ]; then
      echo -e "${RED}❌ Docker build failed${NC}"
      exit 1
    fi
    echo -e "${GREEN}✅ Docker build complete${NC}"
    echo ""
    
    # Start
    echo -e "${YELLOW}[3/4] Starting services...${NC}"
    docker compose up -d
    echo -e "${GREEN}✅ Services started${NC}"
    echo ""
    
    # Wait and verify
    echo -e "${YELLOW}[4/4] Verifying deployment...${NC}"
    sleep 30
    echo ""
    docker compose ps
    echo ""
    echo -e "${GREEN}✅ Full deployment complete!${NC}"
    echo ""
    echo -e "${BLUE}Access points:${NC}"
    echo "  API Gateway:     http://localhost:8080"
    echo "  Eureka Server:   http://localhost:8761"
    echo "  Booking Service: http://localhost:8082"
    echo "  Hotel Service:   http://localhost:8081"
    ;;
  
  help|*)
    echo -e "${YELLOW}Available commands:${NC}"
    echo ""
    echo -e "${GREEN}build${NC}         Build all modules (skip tests)"
    echo -e "${GREEN}docker${NC}        Build modules + Docker images"
    echo -e "${GREEN}start${NC}         Start services with Docker Compose"
    echo -e "${GREEN}stop${NC}          Stop all services"
    echo -e "${GREEN}restart${NC}       Restart services"
    echo -e "${GREEN}logs${NC}          View service logs (logs [service])"
    echo -e "${GREEN}status${NC}        Show service status"
    echo -e "${GREEN}clean${NC}         Remove containers and clean Maven artifacts"
    echo -e "${GREEN}full-deploy${NC}   Complete build + Docker + deploy cycle"
    echo -e "${GREEN}help${NC}          Show this help message"
    echo ""
    echo -e "${YELLOW}Examples:${NC}"
    echo "  ./DEPLOY.sh build"
    echo "  ./DEPLOY.sh docker"
    echo "  ./DEPLOY.sh full-deploy"
    echo "  ./DEPLOY.sh logs booking-service"
    echo "  ./DEPLOY.sh status"
    ;;
esac
