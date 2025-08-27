#!/bin/bash

# Сборка проекта
./mvnw clean package -DskipTests

# Запуск с Docker Compose
docker-compose up -d --build

# Или для Kubernetes:
# kubectl apply -f k8s/namespace.yaml
# kubectl apply -f k8s/postgres.yaml
# kubectl apply -f k8s/redis.yaml
# kubectl apply -f k8s/monitoring.yaml
# docker build -t product-management:latest .
# kubectl apply -f k8s/app.yaml
# kubectl apply -f k8s/vertical-pod-autoscaler.yaml

echo "Приложение запущено. Веб-интерфейс доступен по адресу http://localhost:8080"
echo "Grafana: http://localhost:3000 (логин/пароль: admin/admin)"
echo "Prometheus: http://localhost:9090"