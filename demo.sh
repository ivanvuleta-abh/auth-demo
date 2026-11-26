#!/usr/bin/env bash
set -euo pipefail

BASE=http://localhost:8080

call() {
    curl -s -w " [%{http_code}]\n" "$@"
}

login() {
    curl -s -X POST "$BASE/login" -H "Content-Type: application/json" \
        -d "{\"username\":\"$1\",\"password\":\"$2\"}" | jq -r .token
}

echo "GET /public"
call "$BASE/public"

echo "GET /me without token"
call "$BASE/me"

echo "POST /login with wrong password"
call -X POST "$BASE/login" -H "Content-Type: application/json" -d '{"username":"user","password":"wrong"}'

USER_TOKEN=$(login user password)
echo "user token: $USER_TOKEN"

echo "GET /me as user"
call "$BASE/me" -H "Authorization: Bearer $USER_TOKEN"

echo "GET /admin as user"
call "$BASE/admin" -H "Authorization: Bearer $USER_TOKEN"

ADMIN_TOKEN=$(login admin password)

echo "GET /admin as admin"
call "$BASE/admin" -H "Authorization: Bearer $ADMIN_TOKEN"

echo "GET /me with tampered token"
call "$BASE/me" -H "Authorization: Bearer ${USER_TOKEN}x"
