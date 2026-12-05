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

- JDK (version as in the `pom.xml` files)
- Node.js 18+ and npm
- Docker
- (Optional) Postman for testing the protected APIs

## Getting started

### 1. Start Keycloak

Run Keycloak so it is reachable at `http://127.0.0.1:8443` (adjust the image tag and admin credentials to your setup):

```bash
docker run -p 127.0.0.1:8443:8080 \
  -e KC_BOOTSTRAP_ADMIN_USERNAME=admin \
  -e KC_BOOTSTRAP_ADMIN_PASSWORD=<choose-a-password> \
  quay.io/keycloak/keycloak:<version> start-dev
```

### 2. Configure the realm

In the Keycloak admin console, create a realm named `oauth2-demos` and add these clients:

| Client ID | Type | Notes |
|---|---|---|
| `oauth2-authorization-code-flow` | Confidential | Standard flow on. Redirect URI: `http://localhost:8080/login/oauth2/code/oauth2-authorization-code-flow` |
| `oauth2-client-credentials` | Confidential | Client authentication on, **Service accounts roles** on |
| `oauth2-pkce-demo` | Public | Standard flow on, PKCE method `S256`. Valid redirect URI and web origin: `http://localhost:5173` |

Create at least one test user with a password and a role.

### 3. Set the client secrets

Secrets are **never committed**. Copy each confidential client's secret from Keycloak (Clients → client → Credentials) and provide it as an environment variable:

| Variable | Used by | Keycloak client |
|---|---|---|
| `AUTH_CODE_CLIENT_SECRET` | `auth-code-flow` | `oauth2-authorization-code-flow` |
| `KEYCLOAK_CLIENT_SECRET` | `client`, `pure-client` | `oauth2-client-credentials` |

In IntelliJ, add them under Run → Edit Configurations → Environment variables. On the command line:

```powershell
# PowerShell
$env:KEYCLOAK_CLIENT_SECRET="<secret>"
```

```bash
# bash
export KEYCLOAK_CLIENT_SECRET=<secret>
```
## Run Keycloak

1. Copy `.env.example` to `.env` and fill in the values (never commit `.env`).
2. Start Keycloak with the realm preloaded:
   ```bash
   docker compose up -d
   ```
3. Admin console: http://127.0.0.1:8443 (user `admin`, password from `KEYCLOAK_ADMIN_PASSWORD`).
4. Demo users for the apps: `user` and `admin`, with the password from `DEV_USER_PASSWORD`.

### 4. Run the services

Start each Spring Boot app from its folder (or from your IDE):

```bash
cd client-credentials/resource && ./mvnw spring-boot:run
cd client-credentials/client && ./mvnw spring-boot:run
cd client-credentials/pure-client && ./mvnw spring-boot:run
cd auth-code-flow && ./mvnw spring-boot:run
cd pkce-api && ./mvnw spring-boot:run
```

Then the React app:

```bash
cd web-client
npm install
npm run dev
```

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

## Security notes

- **Secrets stay out of Git.** Configuration reads them from environment variables, and `.env` files and key material are gitignored.
- **Short-lived tokens.** Access tokens expire after about 5 minutes (realm default).
- **Known limitations (being addressed):**
  - The resource servers validate the token issuer but not yet a dedicated audience (`aud`). Tokens currently carry Keycloak's default `account` audience.
  - `react-oauth2-code-pkce` keeps tokens in browser storage by default, which is readable by any XSS bug. A backend-for-frontend would keep tokens server-side.
  - Everything runs over plain HTTP on localhost for development. Do not deploy this configuration as is.

## Roadmap

- [x] MockMvc security tests (admin gets 200, user gets 403, no token gets 401) and a Testcontainers Keycloak integration test
- [x] GitHub Actions CI
- [x] Docker Compose for the full stack, with a Keycloak realm export imported on startup
- [ ] Audience validation and scope-based authorization on the resource servers
- [ ] mTLS between services with a private CA
- [ ] Audit logging of authentication and authorization events, plus metrics
- [ ] Stretch: custom authorization server with Spring Authorization Server, SAML login, Cloud Run deployment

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
