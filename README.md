# auth-demo

Stateless JWT authentication with Spring Boot 4.2 and Java 21. Tokens are signed with HS256 using
Spring Security's OAuth2 resource server and Nimbus.

## Run

```
./mvnw spring-boot:run
```

In a second terminal (needs `curl` and `jq`):

```
./demo.sh
```

## Users

| Username | Password | Role  |
|----------|----------|-------|
| user     | password | USER  |
| admin    | password | ADMIN |

## Endpoints

| Method | Path    | Access                    |
|--------|---------|---------------------------|
| GET    | /public | open                      |
| POST   | /login  | open, returns a JWT       |
| GET    | /me     | any valid token           |
| GET    | /admin  | token with the ADMIN role |

Signing key and token lifetime are set in `src/main/resources/application.properties`.
