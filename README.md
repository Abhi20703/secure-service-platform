# Secure Service Platform
![CI](https://github.com/Abhi20703/secure-service-platform/actions/workflows/ci.yml/badge.svg)

A hands-on implementation of **OAuth 2.0 / OpenID Connect** with **Keycloak**, **Spring Boot** and **React**. It covers the three most common flows (authorization code, client credentials and PKCE) as small, runnable services so each flow can be studied and tested on its own.

> Work in progress: tests, Docker Compose, hardening and mTLS are planned (see [Roadmap](#roadmap)).

<!-- Add a screenshot of the PKCE demo here (crop out any token data):
![PKCE demo](docs/images/pkce-demo.png)
-->

## What's inside

| Module | Role | Flow | Port |
|---|---|---|---|
| `auth-code-flow` | Spring Boot OAuth2 **client**: browser login through Keycloak | Authorization code | 8080 |
| `client-credentials/pure-client` | Service that fetches a token at startup and calls the resource server | Client credentials | 8081 |
| `client-credentials/resource` | Spring Boot OAuth2 **resource server**: validates JWTs from Keycloak | n/a (validates bearer tokens) | 8082 |
| `client-credentials/client` | Service that gets its own token and proxies a call to the resource server | Client credentials | 8083 |
| `pkce-api` | Spring Boot **resource server** protecting the API used by the SPA | n/a (validates bearer tokens) | 8084 |
| `web-client` | React (Vite) single-page app that logs in with PKCE and calls `pkce-api` | Authorization code + PKCE | 5173 |

Keycloak runs separately on port **8443** (realm: `oauth2-demos`).

## Architecture

```mermaid
flowchart LR
    User([User / Browser])
    KC[(Keycloak<br/>realm: oauth2-demos)]

    User -->|login| AC[auth-code-flow :8080]
    AC -->|authorization code| KC

    User --> SPA[web-client React :5173]
    SPA -->|auth code + PKCE| KC
    SPA -->|Bearer JWT| PKCE[pkce-api :8084]
    PKCE -->|validate via issuer / JWKS| KC

    PC[pure-client :8081] -->|client credentials| KC
    CL[client :8083] -->|client credentials| KC
    PC -->|Bearer JWT| RS[resource :8082]
    CL -->|Bearer JWT| RS
    RS -->|validate via issuer / JWKS| KC
```

### The three flows

- **Authorization code**: a server-side web app redirects the user to Keycloak, receives a code, and exchanges it for tokens using a client secret (`auth-code-flow`).
- **Client credentials**: machine-to-machine. A service authenticates as itself with its client ID and secret and calls another service without any user (`client`, `pure-client` to `resource`).
- **PKCE**: for public clients such as a SPA that cannot keep a secret. The app proves it started the login using a hashed code verifier (`web-client` to `pkce-api`).

## Tech stack

- **Backend:** Java, Spring Boot 4.1.x, Spring Security 7.x (`oauth2-client`, `oauth2-resource-server`), Maven
- **Frontend:** React, Vite, [`react-oauth2-code-pkce`](https://www.npmjs.com/package/react-oauth2-code-pkce)
- **Identity provider:** Keycloak (Docker)
- **Tokens:** JWT, validated by the resource servers against the realm's issuer

Check each module's `pom.xml` for the exact Java version.

## Prerequisites

- JDK 21
- Node.js 18+ and npm
- Docker (with Docker Compose)

## Getting started

### 1. Configure your environment

Copy the example file and fill in the values. `.env` is gitignored, so never commit it.

```bash
cp .env.example .env
```

| Variable | Purpose |
|---|---|
| `KEYCLOAK_ADMIN_PASSWORD` | Password for the Keycloak admin console (user `admin`) |
| `AUTH_CODE_CLIENT_SECRET` | Secret for the `oauth2-authorization-code-flow` client |
| `KEYCLOAK_CLIENT_SECRET` | Secret for the `oauth2-client-credentials` client |
| `DEV_USER_PASSWORD` | Password for the demo users `user` and `admin` (local development only) |
| `KEYCLOAK_VERSION` | Keycloak image tag (default `26.0`) |

Use long random values for the two client secrets. On Windows PowerShell:

```powershell
-join ((48..57)+(65..90)+(97..122) | Get-Random -Count 40 | ForEach-Object {[char]$_})
```

### 2. Start Keycloak

```bash
docker compose up -d
```

On first start Keycloak imports the realm from [`keycloak/realm-oauth2-demos.json`](keycloak/realm-oauth2-demos.json), so no manual setup is needed:

| Item | Details |
|---|---|
| Realm | `oauth2-demos` |
| Clients | `oauth2-authorization-code-flow` (confidential), `oauth2-client-credentials` (service account), `oauth2-pkce-demo` (public, PKCE `S256`) |
| Roles | `admin`, `user` |
| Demo users | `user` (role `user`) and `admin` (roles `admin`, `user`), password from `DEV_USER_PASSWORD` |
| Admin console | http://127.0.0.1:8443, user `admin`, password from `KEYCLOAK_ADMIN_PASSWORD` |

The realm is recreated from the JSON file on every fresh start, so `docker compose down` discards changes made in the admin console. To keep a change, edit the JSON file.

### 3. Run the Spring Boot services

Each confidential client reads its secret from an environment variable. Set the same values you put in `.env`:

| Variable | Used by |
|---|---|
| `AUTH_CODE_CLIENT_SECRET` | `auth-code-flow` |
| `KEYCLOAK_CLIENT_SECRET` | `client-credentials/client` and `client-credentials/pure-client` |

In IntelliJ, add them under Run → Edit Configurations → Environment variables. From a terminal (PowerShell shown):

```powershell
$env:KEYCLOAK_CLIENT_SECRET="<secret>"
```

Start the services, each on its own port:

```bash
cd client-credentials/resource && ./mvnw spring-boot:run      # 8082
cd client-credentials/client && ./mvnw spring-boot:run        # 8083
cd client-credentials/pure-client && ./mvnw spring-boot:run   # 8081
cd auth-code-flow && ./mvnw spring-boot:run                   # 8080
cd pkce-api && ./mvnw spring-boot:run                         # 8084
```

### 4. Run the React app

```bash
cd web-client
npm install
npm run dev     # http://localhost:5173
```

## Tests

The `pkce-api` module has MockMvc security tests that run without Keycloak or any other service, using signed-out requests and mock JWTs:

```bash
cd pkce-api
./mvnw test
```

They cover: unauthenticated requests are rejected (401), valid tokens are accepted (200), a normal user is denied the admin endpoint (403), an admin is allowed, Keycloak realm roles are mapped to Spring authorities, and CORS preflight requests are allowed only from the React origin. The same tests run on every push through GitHub Actions.

## Role-based access

`pkce-api` maps the token's realm roles (`realm_access.roles`) to Spring Security authorities.

| Endpoint | Requirement | `user` | `admin` |
|---|---|---|---|
| `GET /api/home` | any valid token | 200 | 200 |
| `GET /api/admin` | realm role `admin` | 403 | 200 |

## Trying it out

**Authorization code:** open `http://localhost:8080`. You are redirected to Keycloak, log in, and return to the app.

**PKCE:** open `http://localhost:5173`, click **Login**, then **Call API**. The message from `pkce-api` appears, along with the decoded token claims.

**Client credentials:**

1. Call the resource server without a token. Expected: `401 Unauthorized`.

   ```bash
   curl -i http://127.0.0.1:8082/<path>
   ```

2. Get a token:

   ```bash
   curl -X POST "http://127.0.0.1:8443/realms/oauth2-demos/protocol/openid-connect/token" \
     -d "grant_type=client_credentials" \
     -d "client_id=oauth2-client-credentials" \
     -d "client_secret=<secret>"
   ```

3. Call the resource server with `Authorization: Bearer <access_token>`. Expected: `200 OK`.

`client` (port 8083) does steps 2 and 3 for you when you call its proxy endpoint, and `pure-client` does it at startup (see its console log).

### Role-based access in the React demo

Signed in as `user`, the admin endpoint is denied. Signed in as `admin`, it is allowed.

| `user`: `/api/home` | `user`: `/api/admin` | `admin`: `/api/admin` |
|---|---|---|
| ![200](docs/images/pkce-user-200.png) | ![403](docs/images/pkce-user-403.png) | ![200](docs/images/pkce-admin-200.png) |

## Mutual TLS (client to resource)

Run `resource` and `client` with the `mtls` Spring profile to require client certificates.

1. Generate a local CA and certificates: `bash certs/generate-certs.sh` (output is gitignored).
2. Start both services with the Active profile `mtls` and `MTLS_CERT_DIR=<absolute path to certs>`.
   `pure-client` uses plain HTTP, so leave it stopped.
3. Verify the handshake:

```bash
# With the client certificate: accepted
echo | openssl s_client -connect localhost:8082 -CAfile certs/ca.crt \
  -cert certs/client.crt -key certs/client.key 2>&1 | grep "Verify return code"
# -> Verify return code: 0 (ok)

# Without it: refused
echo | openssl s_client -connect localhost:8082 -CAfile certs/ca.crt 2>&1 | grep -i alert
# -> tlsv13 alert certificate required
```

Calling `http://localhost:8083/proxy` with a valid token makes `client` call `resource` over mTLS and returns the data.

## Security notes

- **Secrets stay out of Git.** Configuration reads them from environment variables, and `.env` files and key material are gitignored.
- **Short-lived tokens.** Access tokens expire after 5 minutes (`accessTokenLifespan: 300` in the realm file).
- **No password grant.** Direct access (password) grants are disabled on all clients. Users sign in through the browser flows only.
- **Audience validation in `pkce-api`.** A custom token validator requires `aud: pkce-api`, so the API rejects validly signed tokens issued for other clients. Verified with unit tests and a negative test using a client-credentials token (401).
- **Role-based access.** Keycloak realm roles are mapped to Spring authorities, and `/api/admin` requires the `admin` role (covered by MockMvc tests).
- Audience validation is enforced in both APIs (pkce-api requires aud: pkce-api, resource requires aud: resource-api)

### Known limitations

- `react-oauth2-code-pkce` keeps tokens in browser storage by default, which is readable by any XSS bug. A backend-for-frontend would keep tokens server-side.
- Everything runs over plain HTTP on localhost, and Keycloak runs in development mode (`start-dev`). Do not deploy this configuration as is.

## Roadmap

## Roadmap

- [x] MockMvc security tests and GitHub Actions CI
- [x] Docker Compose for Keycloak with automatic realm import
- [x] Role-based authorization with tests
- [x] Audience validation in `pkce-api` and `resource`
- [x] Mutual TLS between `client` and `resource` (opt-in `mtls` profile)

### Future work

- Audit logging of authentication and authorization events, plus metrics
- Spring services in Docker Compose (Keycloak already runs there)
- SAML login with Keycloak as the identity provider
- Custom authorization server with Spring Authorization Server
- Cloud Run deployment

## Repository layout

```
secure-service-platform/
├── auth-code-flow/          # OAuth2 client, authorization code flow
├── client-credentials/
│   ├── client/              # service that proxies calls using a client-credentials token
│   ├── pure-client/         # service that fetches a token at startup
│   └── resource/            # resource server (JWT validation)
├── pkce-api/                # resource server for the SPA
├── web-client/              # React + PKCE single-page app
└── README.md
```

## What I learned

- How the authorization code, client credentials and PKCE flows differ, and when to use each
- How resource servers validate JWTs from an issuer without calling the identity provider on every request
- How Keycloak realms, clients, roles and service accounts fit together
- Debugging real-world integration issues: port clashes, secret handling, stale builds and CORS
