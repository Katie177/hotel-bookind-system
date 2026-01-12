#!/bin/bash

# Colors for output
GREEN='\033[0;32m'
BLUE='\033[0;34m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

echo -e "${BLUE}╔════════════════════════════════════════════════════════════╗${NC}"
echo -e "${BLUE}║         Hotel Booking System - Build Script               ║${NC}"
echo -e "${BLUE}╚════════════════════════════════════════════════════════════╝${NC}"
echo ""

# Parse arguments
BUILD_TYPE="${1:-full}"
DISABLE_TESTS="-Dspring.cloud.compatibility-verifier.enabled=false"

case $BUILD_TYPE in
  fast)
    echo -e "${YELLOW}Building in FAST mode (skip tests)${NC}"
    CMD="mvn clean package -DskipTests -q $DISABLE_TESTS"
    ;;
  full)
    echo -e "${YELLOW}Building in FULL mode (run all tests)${NC}"
    CMD="mvn clean package -q $DISABLE_TESTS"
    ;;
  docker)
    echo -e "${YELLOW}Building in DOCKER mode (skip tests + build images)${NC}"
    CMD="mvn clean package -DskipTests -q $DISABLE_TESTS && docker compose build"
    ;;
  compile)
    echo -e "${YELLOW}Building in COMPILE mode (compile only)${NC}"
    CMD="mvn clean compile -q $DISABLE_TESTS"
    ;;
  test)
    echo -e "${YELLOW}Running TESTS only${NC}"
    CMD="mvn test -q $DISABLE_TESTS"
    ;;
  *)
    echo -e "${YELLOW}Usage: ./BUILD.sh [fast|full|docker|compile|test]${NC}"
    echo -e "${YELLOW}  fast     - Skip tests, build JARs quickly${NC}"
    echo -e "${YELLOW}  full     - Run all tests (default)${NC}"
    echo -e "${YELLOW}  docker   - Skip tests, build Docker images${NC}"
    echo -e "${YELLOW}  compile  - Compile only, no packaging${NC}"
    echo -e "${YELLOW}  test     - Run tests only${NC}"
    exit 1
    ;;
esac

echo ""
echo -e "${BLUE}Starting build...${NC}"
echo ""

cd "$(dirname "$0")"

# Run build
if eval $CMD; then
    echo ""
    echo -e "${GREEN}╔════════════════════════════════════════════════════════════╗${NC}"
    echo -e "${GREEN}║              ✅ BUILD SUCCESSFUL!                         ║${NC}"
    echo -e "${GREEN}╚════════════════════════════════════════════════════════════╝${NC}"
    echo ""
    echo -e "${GREEN}Build artifacts location:${NC}"
    echo "  - eureka-server/target/eureka-server-1.0.0.jar"
    echo "  - api-gateway/target/api-gateway-1.0.0.jar"
    echo "  - booking-service/target/booking-service-1.0.0.jar"
    echo "  - hotel-service/target/hotel-service-1.0.0.jar"
    echo ""
    echo -e "${GREEN}Next steps:${NC}"
    if [ "$BUILD_TYPE" = "docker" ]; then
        echo "  Docker images built. Start services with:"
        echo "  $ docker compose up -d"
    else
        echo "  To build Docker images:"
        echo "  $ docker compose build"
        echo ""
        echo "  To start services:"
        echo "  $ docker compose up -d"
    fi
    exit 0
else
    echo ""
    echo -e "${RED}╔════════════════════════════════════════════════════════════╗${NC}"
    echo -e "${RED}║              ❌ BUILD FAILED!                             ║${NC}"
    echo -e "${RED}╚════════════════════════════════════════════════════════════╝${NC}"
    exit 1
fi
