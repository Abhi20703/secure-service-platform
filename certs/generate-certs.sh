#!/usr/bin/env bash
# Generates a private CA plus a server certificate (resource) and a client
# certificate (client) for the local mTLS demo. Output stays in this folder and
# is gitignored. Run from anywhere: bash certs/generate-certs.sh
set -euo pipefail
export MSYS_NO_PATHCONV=1   # stops Git Bash on Windows from rewriting "/CN=..."
cd "$(dirname "$0")"

# 1. Private certificate authority (valid for ~2 years)
openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:3072 -out ca.key
openssl req -x509 -new -key ca.key -sha256 -days 730 -subj "/CN=Demo Local CA" \
  -addext "basicConstraints=critical,CA:TRUE" \
  -addext "keyUsage=critical,keyCertSign,cRLSign" \
  -out ca.crt

# 2. Helper: issue a certificate signed by the CA
issue() {
  local name="$1" subject="$2" extensions="$3"
  openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:3072 -out "$name.key"
  openssl req -new -key "$name.key" -subj "$subject" -out "$name.csr"
  printf "%s\n" "$extensions" > "$name.ext"
  openssl x509 -req -in "$name.csr" -CA ca.crt -CAkey ca.key -CAcreateserial \
    -out "$name.crt" -days 365 -sha256 -extfile "$name.ext"
  rm -f "$name.csr" "$name.ext"
}

# 3. Server certificate: valid for localhost and 127.0.0.1
issue resource "/CN=resource" "basicConstraints=CA:FALSE
extendedKeyUsage=serverAuth
subjectAltName=DNS:localhost,IP:127.0.0.1"

# 4. Client certificate: proves the caller's identity to the server
issue client "/CN=client" "basicConstraints=CA:FALSE
extendedKeyUsage=clientAuth"

# 5. Sanity check
openssl verify -CAfile ca.crt resource.crt client.crt
echo "Done. Created: ca.crt resource.crt resource.key client.crt client.key"