#!/usr/bin/env bash
# Jednorazové zostavenie, otestovanie a nasadenie prototypu ("Vytvor a nasaď na jeden krát")
set -euo pipefail

echo "==> 1/3 Spúšťam automatizované testy (bez GUI)..."
docker run --rm -v "$(pwd)/app:/src" -w /src maven:3.9.9-eclipse-temurin-21 mvn -q test

echo "==> 2/3 Zostavujem a nasadzujem kontajnery cez Docker Compose..."
docker compose up -d --build

echo "==> 3/3 Overujem dostupnosť aplikácie..."
for i in $(seq 1 30); do
  if curl -fsS "${APP_PUBLIC_URL:-http://localhost:8080}/" >/dev/null 2>&1; then
    echo "Prototyp úspešne nasadený na ${APP_PUBLIC_URL:-http://localhost:8080}"
    exit 0
  fi
  sleep 2
done

echo "Aplikácia neodpovedala v časovom limite – skontrolujte logy: docker compose logs app" >&2
exit 1
