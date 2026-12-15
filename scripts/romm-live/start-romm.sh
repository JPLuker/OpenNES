#!/usr/bin/env bash
# Starts a throwaway RomM server in Docker for the live sync test, with a
# made-up admin account and the NES files in $1. Writes a client token to
# $2. Everything is local and deleted by `docker rm -f romm romm-db`.
set -euo pipefail
roms="$(cd "$1" && pwd)"
token_file="$2"
version="${ROMM_VERSION:-5.4.1}"
url="http://127.0.0.1:8080"
lab="$(mktemp -d)"
mkdir -p "$lab/library/roms/nes" "$lab/assets" "$lab/resources" "$lab/config"
cp "$roms"/*.nes "$lab/library/roms/nes/"
user="tester"
pass="Test-$(head -c 9 /dev/urandom | od -An -tx1 | tr -d ' \n')"

docker rm -f romm romm-db >/dev/null 2>&1 || true
docker run -d --name romm-db --network host \
  -e MARIADB_ROOT_PASSWORD=rootpw -e MARIADB_DATABASE=romm \
  -e MARIADB_USER=romm-user -e MARIADB_PASSWORD=rommpw mariadb:11 >/dev/null
for _ in $(seq 60); do
  docker exec romm-db mariadb -uromm-user -prommpw -e 'select 1' romm >/dev/null 2>&1 && break
  sleep 2
done
docker run -d --name romm --network host \
  -e IPV4_ONLY=true -e DB_HOST=127.0.0.1 -e DB_NAME=romm \
  -e DB_USER=romm-user -e DB_PASSWD=rommpw \
  -e ROMM_AUTH_SECRET_KEY="$(head -c 32 /dev/urandom | od -An -tx1 | tr -d ' \n')" \
  -e HASHEOUS_API_ENABLED=false \
  -v "$lab/library:/romm/library" -v "$lab/assets:/romm/assets" \
  -v "$lab/resources:/romm/resources" -v "$lab/config:/romm/config" \
  "rommapp/romm:$version" >/dev/null
for _ in $(seq 90); do
  curl -sf -c "$lab/cj" "$url/api/heartbeat" >/dev/null 2>&1 && break
  sleep 2
done
csrf="$(awk '$6 == "romm_csrftoken" {print $7}' "$lab/cj")"
curl -sf -b "$lab/cj" -H "x-csrftoken: $csrf" -H 'Content-Type: application/json' \
  -d "{\"username\":\"$user\",\"password\":\"$pass\",\"email\":\"tester@example.invalid\",\"role\":\"admin\"}" \
  "$url/api/users" >/dev/null
oauth="$(curl -sf "$url/api/token" \
  --data-urlencode grant_type=password --data-urlencode "username=$user" --data-urlencode "password=$pass" \
  --data-urlencode 'scope=me.read me.write roms.read platforms.read assets.read assets.write devices.read devices.write tasks.run' \
  | python3 -c 'import json,sys; print(json.load(sys.stdin)["access_token"])')"
curl -sf -X POST -H "Authorization: Bearer $oauth" -H 'Content-Type: application/json' -d '{}' "$url/api/tasks/scan" >/dev/null
for _ in $(seq 60); do
  n="$(curl -sf -H "Authorization: Bearer $oauth" "$url/api/roms?limit=50" | python3 -c 'import json,sys; print(len(json.load(sys.stdin)["items"]))' || echo 0)"
  [ "$n" -ge "$(ls "$roms"/*.nes | wc -l)" ] && break
  sleep 2
done
curl -sf -H "Authorization: Bearer $oauth" -H 'Content-Type: application/json' \
  -d '{"name":"opennes-contract","scopes":["me.read","platforms.read","roms.read","assets.read","assets.write","devices.read","devices.write"]}' \
  "$url/api/client-tokens" | python3 -c 'import json,sys; print(json.load(sys.stdin)["raw_token"])' > "$token_file"
echo "RomM $version is up at $url with $n game(s)."
