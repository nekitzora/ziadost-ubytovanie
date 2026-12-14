#!/usr/bin/env bash
# Nasadenie najnovšej verzie z vetvy main na serveri.
# Spúšťa ho GitHub Actions cez SSH (deploy kľúč má v authorized_keys vynútený príkaz na tento skript).
# Na serveri je nainštalovaný ako ~/deploy-ziadost.sh (mimo repozitára, aby ho git pull neprepisoval počas behu).
set -euo pipefail

REPO_DIR="${REPO_DIR:-$HOME/ziadost-ubytovanie}"

# Iba jedno nasadenie naraz
exec 9>/tmp/deploy-ziadost.lock
flock 9

cd "$REPO_DIR"

echo "==> Aktualizujem kód z GitHubu..."
git fetch --quiet origin main
git merge --ff-only origin/main
echo "    verzia: $(git log --oneline -1)"

echo "==> Zostavujem a reštartujem kontajnery..."
docker compose up -d --build
docker image prune -f >/dev/null

echo "==> Overujem dostupnosť aplikácie..."
for i in $(seq 1 60); do
  if curl -fs -o /dev/null http://127.0.0.1:8080/; then
    echo "Nasadené: $(git rev-parse --short HEAD)"
    exit 0
  fi
  sleep 3
done

echo "Aplikácia neodpovedala v časovom limite" >&2
docker compose logs --no-color --tail 100 app >&2
exit 1
