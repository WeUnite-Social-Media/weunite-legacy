# API production profile

How `apps/api` runs in production, and what to change when it outgrows one instance.

## Activating it

- `SPRING_PROFILES_ACTIVE=prod` loads `apps/api/src/main/resources/application-prod.properties` on top of `application.properties`.
- The runtime stage of `apps/api/Dockerfile` sets it by default. The `dev` stage (used by every compose file in `infra/docker`) does not, so local development is unchanged.

## What the profile changes

| Area | Dev (default) | Prod |
| --- | --- | --- |
| SQL logging | `show-sql=true` | off |
| DB / CORS settings | localhost fallbacks | required env vars, startup fails without them |
| Flyway | `baseline-on-migrate=true` | `false`: never baseline an unknown schema |
| Errors | Spring defaults | no stack trace, message or binding errors in bodies |
| Actuator | defaults | only `/actuator/health`, no details, mail check excluded |
| OpenAPI / Swagger UI | on | off |
| Proxy headers | ignored | `forward-headers-strategy=framework` (TLS ends at the load balancer) |
| Shutdown | immediate | graceful, 20 s drain |

DevTools needs no prod setting: it is an `optional` dependency, so `spring-boot-maven-plugin` leaves it out of the packaged jar, and it disables itself under `java -jar`.

### Required environment

`DB_HOST`, `DB_NAME`, `DB_USERNAME`, `DB_PASSWORD`, `CORS_ALLOWED_ORIGINS`, `JWT_PUBLIC_KEY`, `JWT_PRIVATE_KEY`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`, `CLOUDINARY_URL`. Optional: `DB_PORT` (5432), `DB_POOL_SIZE` (10), `SERVER_PORT` (8080).

## WebSocket origins

`/ws` (STOMP over SockJS) accepts browser handshakes only from `app.cors.allowed-origins`, the same list as REST CORS. An unknown `Origin` gets 403. Native clients such as the Flutter app send no `Origin` header and are allowed; they are still authenticated by the JWT in the STOMP `CONNECT` frame.

## Media

All uploads go to Cloudinary (`common/storage`). The API no longer serves a local `uploads/` folder: a container's disk is lost on redeploy and not shared between instances.

## Scaling past one instance

Two pieces of in-memory state are correct only while exactly one instance runs. Do these before running two or more replicas.

### 1. Auth rate limiter -> Redis

The auth rate limiter proposed in PR #97 is in memory. It counts per instance, so N replicas allow N times the limit, and a restart resets it.

- Add `spring-boot-starter-data-redis` and a managed Redis (Upstash, ElastiCache, Redis Cloud).
- Use Bucket4j with its Redis backend (`bucket4j-redis`, Lettuce proxy manager), keyed by `ip + endpoint` (and by email for login), so every replica shares one bucket.
- Keep the current interface so controllers do not change; select the implementation by property (`app.rate-limit.store=memory|redis`), memory in dev and tests.
- Fail open with a log line if Redis is unreachable, so a Redis outage does not lock everyone out of login.

### 2. STOMP simple broker -> broker relay

`enableSimpleBroker` keeps subscriptions in one JVM: a message sent through instance A never reaches a user connected to instance B.

- Run a STOMP-capable broker: RabbitMQ with the `rabbitmq_stomp` plugin (Amazon MQ for RabbitMQ works), or ActiveMQ Artemis.
- In `WebSocketConfig.configureMessageBroker`, replace `enableSimpleBroker("/topic", "/queue")` with `enableStompBrokerRelay("/topic", "/queue")` plus `setRelayHost`, `setRelayPort`, `setClientLogin`/`setClientPasscode` and `setSystemLogin`/`setSystemPasscode` from env, behind a property so dev keeps the simple broker.
- Add `spring-boot-starter-reactor-netty` (the relay's TCP client).
- `/user/...` destinations then need `setUserDestinationBroadcast("/topic/unresolved-user")` and `setUserRegistryBroadcast("/topic/user-registry")` so instances can find a user's session.
- RabbitMQ topic names use `.` not `/`; check existing destinations such as `/topic/conversation/{id}` against the broker's naming rules before switching.
- Until then, run one replica, or use sticky sessions only as a stopgap: they keep a user's socket on one node but do not deliver messages sent from another node.

Online presence (`UserPresenceEventListener`) follows STOMP connect/disconnect events, so it also needs the relay to be correct across instances.

Before adding replicas, also check new code for caches or maps held in services and move shared ones to Redis.
