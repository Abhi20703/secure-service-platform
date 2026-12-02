# Secure Service Platform

OAuth 2.0 / OIDC with Keycloak, Spring Boot and React.

## Modules
- `auth-code-flow`: Spring Boot OAuth2 client (authorization code)
- `client-credentials`: machine-to-machine flow (client, pure-client, resource server)
- `pkce-api` + `web-client`: Spring Boot resource server and React SPA (PKCE)

## Stack
Java 21, Spring Boot, Spring Security, Keycloak, React (Vite), Docker

## How to run
1. Start Keycloak (describe how you run it, and the realm name)
2. Start each Spring Boot app (`./mvnw spring-boot:run`, with ports)
3. Start the React app (`cd web-client && npm install && npm run dev`)