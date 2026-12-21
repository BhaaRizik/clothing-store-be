# clothing-store-be

Spring Boot 4 (Java 25) backend for the Clothing Store. Data is stored in MongoDB via Spring Data MongoDB.

## Configuration

The backend has no `.env` files and no default profile. You choose the profile when you start the app.

| File | Purpose |
|---|---|
| `src/main/resources/application.yaml` | Every property key. Environment-specific keys are bound to environment-variable placeholders with no defaults, for example `spring.mongodb.uri: ${MONGODB_URI}`. Fixed tunables such as the pagination limits also live here. |
| `src/main/resources/application-local.yaml` | Only the variable values for local development (`MONGODB_URI`, `FRONTEND_ORIGINS`, `JWT_SECRET`, `PAYMENT_PROVIDER`, `PAYMENT_RETURN_BASE_URL`). |
| `src/main/resources/application-prod.yaml` | Only the variable values for production. Secrets are deliberately empty (`''`); the deployment environment supplies them. |
| `src/test/resources/application-test.yaml` | Variable values for the test suite, activated with `@ActiveProfiles("test")`. Testcontainers (`@ServiceConnection`) overrides the Mongo connection. |

### How the YAML pattern works

`application.yaml` says *which* property reads *which* variable:

```yaml
spring:
  mongodb:
    uri: ${MONGODB_URI}
```

The profile file says what the variable is for that environment:

```yaml
MONGODB_URI: mongodb://localhost:27017/clothing_store
```

Spring resolves `${MONGODB_URI}` against all property sources. OS environment variables have a higher precedence than any YAML file, so a real `MONGODB_URI` environment variable always overrides the value in the profile file. Render relies on this.

There is no `spring.profiles.active` in any YAML file. If you start the app without a profile, the placeholders cannot be resolved and startup fails immediately.

### Environment variables

| Variable | Property | local value | prod value | Description |
|---|---|---|---|---|
| `MONGODB_URI` | `spring.mongodb.uri` | `mongodb://localhost:27017/clothing_store` | `''` (must be set in the environment) | MongoDB connection string, including the database name. In prod this is the Atlas `mongodb+srv://...` URI. Never commit it. |
| `FRONTEND_ORIGINS` | `app.cors.allowed-origins` | `http://localhost:5173` | `''` (must be set in the environment) | Comma-separated list of browser origins allowed to call `/api/**`, for example `https://shop.example.com,https://www.shop.example.com`. Spaces around entries are trimmed. Wildcards, paths and trailing slashes are rejected at startup. |
| `STORE_CURRENCY` | `store.currency` | `ILS` | `ILS` | ISO 4217 code returned with every price |
| `CART_MAX_ITEM_QUANTITY` | `app.cart.max-item-quantity` | `10` (default in `application.yaml`) | `10` (default) | Maximum units of **one cart line**, that is one size/color variant. Must be positive. Requests above it get `400 VALIDATION_ERROR`; adding to a line past it gets `409 CART_ITEM_LIMIT_EXCEEDED`. |
| `CART_INACTIVE_EXPIRY` | `app.cart.inactive-cart-expiry` | `30d` (default) | `30d` (default) | How long a cart may stay untouched before MongoDB deletes it (TTL index on `carts.updatedAt`). Spring duration format, for example `30d`, `12h`, `90m`. |
| `PORT` | `server.port` | `8080` | set by Render | HTTP port |
| `I18N_SUPPORTED_LANGUAGES` | `app.i18n.supported-languages` | `he,en,ar` (default in `application.yaml`) | `he,en,ar` (default) | Comma-separated language codes the API can answer in. Matched against the `Accept-Language` request header. |
| `I18N_FALLBACK_LANGUAGE` | `app.i18n.fallback-language` | `en` (default) | `en` (default) | Language used when the request has no supported language, and the per-field fallback when a translation is missing. |
| `SERVER_ERROR_PATH` | `server.error.path` | `/error` (default in `application.yaml`) | `/error` (default) | Path of the fallback endpoint that renders servlet-level errors (filter exceptions, `sendError`) as `application/problem+json`. Same in every profile, so it is not set in the profile files. |
| `JWT_SECRET` | `app.security.jwt.secret` | a dev-only value in `application-local.yaml` | not in the file (must be set in the environment) | HMAC key that signs and verifies admin and customer access tokens (HS256). At least 32 bytes; startup fails if it is missing or shorter. Generate one with `openssl rand -base64 48`. Never commit the production value. Changing it signs every admin and customer out. |
| `JWT_ISSUER` | `app.security.jwt.issuer` | `clothing-store-be` (default in `application.yaml`) | `clothing-store-be` (default) | `iss` claim written into tokens; tokens with another issuer are rejected. |
| `ADMIN_TOKEN_TTL` | `app.security.jwt.access-token-ttl` | `2h` (default) | `2h` (default) | Lifetime of an admin access token. Spring duration format. There is no refresh token: the admin signs in again after it expires. |
| `CUSTOMER_TOKEN_TTL` | `app.security.jwt.customer-access-token-ttl` | `24h` (default in `application.yaml`) | `24h` (default) | Lifetime of a customer access token from registration or customer sign-in. Spring duration format, at least 1 second. There is no refresh token: the customer signs in again after it expires. |
| `ACCOUNT_ORDERS_MAX_PAGE`, `ACCOUNT_ORDERS_MAX_PAGE_SIZE`, `ACCOUNT_ORDERS_DEFAULT_PAGE_SIZE` | `app.account.orders.pagination.{max-page,max-page-size,default-page-size}` | `10000`, `50`, `20` (defaults) | `10000`, `50`, `20` (defaults) | Pagination limits of `GET /api/v1/account/orders` (see [Pagination limits](#pagination-limits)). |
| `JWT_CLOCK_SKEW` | `app.security.jwt.clock-skew` | `60s` (default in `application.yaml`) | `60s` (default) | Tolerance for clock differences when checking a token's `exp` and `nbf`. Must not be negative. A token without `exp` is always rejected. |
| `LOGIN_MAX_FAILED_ATTEMPTS` | `app.security.login.max-failed-attempts` | `5` (default) | `5` (default) | Failed admin or customer logins allowed for one email within `LOGIN_LOCKOUT_WINDOW` before further attempts get `429`. |
| `LOGIN_LOCKOUT_WINDOW` | `app.security.login.lockout-window` | `15m` (default) | `15m` (default) | Window in which failures are counted, and how long the lockout lasts after the last allowed failure. |
| `CHECKOUT_PAYMENT_TTL` | `app.checkout.payment-ttl` | `30m` (default in `application.yaml`) | `30m` (default) | How long a started payment can be completed. After it, polling turns a pending payment into `EXPIRED` and the mock provider refuses completion. Must be at least 1 second. |
| `ORDER_NUMBER_MAX_ATTEMPTS` | `app.checkout.order-number-max-attempts` | `5` (default) | `5` (default) | How many random order numbers are tried when one collides with an existing order. |
| `CHECKOUT_DELIVERY_ENABLED` | `app.checkout.fulfillment.delivery.enabled` | `true` (default) | `true` (default) | Offer home delivery. At least one fulfillment method must be enabled or startup fails. |
| `CHECKOUT_DELIVERY_FEE` | `app.checkout.fulfillment.delivery.fee` | `30.00` (default) | `30.00` (default) | Delivery fee in `STORE_CURRENCY`. At least `0.00`, at most 2 decimals. |
| `CHECKOUT_PICKUP_ENABLED` | `app.checkout.fulfillment.pickup.enabled` | `true` (default) | `true` (default) | Offer store pickup (always free). |
| `CHECKOUT_PICKUP_INSTRUCTIONS_HE`, `CHECKOUT_PICKUP_INSTRUCTIONS_EN`, `CHECKOUT_PICKUP_INSTRUCTIONS_AR` | `app.checkout.fulfillment.pickup.instructions.{he,en,ar}` | store address text (default) | store address text (default) | Pickup instructions per language, returned in the resolved language with the usual fallback. The defaults name the store: Sarona Market, Aluf Kalman Magen St 3, Tel Aviv-Yafo. |
| `PAYMENT_PROVIDER` | `app.payment.provider` | `mock` | `mock` (explicit decision for the demo deployment) | Which `PaymentGateway` adapter is active. There is **no default**: a missing value fails startup (`Could not resolve placeholder 'PAYMENT_PROVIDER'`), and a value without a matching adapter fails with `required a bean of type 'PaymentGateway' that could not be found`. Only `mock` exists today. When it is active the app logs a WARN at startup: `Mock payment provider is active: payments are simulated and nothing is charged`. To take real payments, add an adapter (see [Adding a real provider](#adding-a-real-provider)) and set this variable on the deployment, which overrides the profile file. |
| `PAYMENT_RETURN_BASE_URL` | `app.payment.return-base-url` | `http://localhost:5173` | `''` (must be set in the environment) | Storefront origin the provider sends the browser back to (`<base>/checkout/result/<paymentId>`) and, for the mock, the origin of the simulated provider page (`<base>/checkout/mock-payment/<providerPaymentId>`). Same format rules as `FRONTEND_ORIGINS`, single value. |
| `PAYMENT_MOCK_WEBHOOK_SECRET` | `app.payment.mock.webhook-secret` | empty (default) | empty (default) | HMAC-SHA256 key of the mock provider's webhook signatures. Must be empty or at least 32 characters; anything shorter fails startup. When empty, a random 32-byte key is generated at every start (logged at INFO without the key), which is enough because the mock signs and verifies in the same process. Set it only to post hand-signed events to the webhook. |
| `SPRING_PROFILES_ACTIVE` | `spring.profiles.active` | — | `prod` | The profile to use, given at run time only |

With the `prod` profile and no environment variables, startup fails fast:

- An empty `FRONTEND_ORIGINS` fails `CorsProperties` validation (`app.cors.allowedOrigins: must not be empty`).
- A missing `JWT_SECRET` fails with `Could not resolve placeholder 'JWT_SECRET'`, and one shorter than 32 bytes fails `JwtProperties` validation (`app.security.jwt.secret: must be at least 32 characters long`).
- An empty `PAYMENT_RETURN_BASE_URL` fails `PaymentProperties` validation (`app.payment.returnBaseUrl: must not be blank`).
- An empty `MONGODB_URI` fails when the Mongo client is created (`The connection string is invalid. Connection strings must start with either 'mongodb://' or 'mongodb+srv://'`). It never falls back to `localhost`.

### Pagination limits

These limits are configured in `application.yaml` under `app.catalog.pagination` and bound to `CatalogPaginationProperties`:

| Key | Value | Meaning |
|---|---|---|
| `max-page` | `10000` | Highest allowed zero-based `page` index. This keeps `page * size` within the range Spring Data MongoDB can skip. |
| `max-page-size` | `50` | Highest allowed `size` |
| `default-page-size` | `20` | `size` when the request omits it |

Values above a maximum return `400 VALIDATION_ERROR` with, for example, `errors: [{ "field": "page", "message": "must be less than or equal to 10000" }]`.

The admin order list has its own limits under `app.admin.orders.pagination`, bound to `AdminOrderPaginationProperties`: `max-page` `10000`, `max-page-size` `100`, `default-page-size` `20`. All values must be positive or startup fails.

Search and filter limits live under `app.catalog.search` (`max-query-length` `100`, bound to `CatalogSearchProperties`) and `app.catalog.filters` (`max-selected-values` `20` and `size-order` `[XS, S, M, L, XL, XXL]`, bound to `CatalogFilterProperties`).

Admin catalog input limits live under `app.catalog.content`, bound to `CatalogContentProperties`. Every value must be positive or startup fails:

| Key | Variable | Default | Meaning |
|---|---|---|---|
| `max-name-length` | `CATALOG_MAX_NAME_LENGTH` | `200` | Longest category or product name, per language |
| `max-description-length` | `CATALOG_MAX_DESCRIPTION_LENGTH` | `5000` | Longest category or product description, per language |
| `max-image-url-length` | `CATALOG_MAX_IMAGE_URL_LENGTH` | `2048` | Longest image URL |
| `max-brand-length` | `CATALOG_MAX_BRAND_LENGTH` | `100` | Longest product brand |
| `max-image-alt-length` | `CATALOG_MAX_IMAGE_ALT_LENGTH` | `300` | Longest image alternative text, per language |
| `max-images-per-product` | `CATALOG_MAX_IMAGES_PER_PRODUCT` | `20` | Most images on one product |

Variant rules live under `app.catalog.variants`, bound to `CatalogVariantProperties`: `allowed-sizes` (`CATALOG_ALLOWED_SIZES`, comma-separated, default `XS,S,M,L,XL,XXL,35,36,...,47`; must not be empty), `max-sku-length` (`CATALOG_MAX_SKU_LENGTH`, default `64`, positive) and `max-stock-quantity` (`CATALOG_MAX_STOCK_QUANTITY`, default `1000000`, positive; the highest `stockQuantity` and `expectedStockQuantity` an admin may send, which keeps stock far from integer overflow when checkout restores it).

The admin product list has its own limits under `app.admin.products.pagination`, bound to `AdminProductPaginationProperties` and to the `ADMIN_PRODUCTS_MAX_PAGE`, `ADMIN_PRODUCTS_MAX_PAGE_SIZE` and `ADMIN_PRODUCTS_DEFAULT_PAGE_SIZE` variables: `max-page` `10000`, `max-page-size` `100`, `default-page-size` `20`. All values must be positive or startup fails.

The customer order history (`GET /api/v1/account/orders`) has its own limits under `app.account.orders.pagination`, bound to `AccountOrderPaginationProperties` and to the `ACCOUNT_ORDERS_*` variables, with the same defaults (`10000`, `50`, `20`) and the same error format.

### Cart limits

`app.cart` in `application.yaml` is bound to `CartProperties`. Both keys have defaults (`10` and `30d`), so profile files do not need to set them. At startup the backend creates the TTL index `ttl_carts_updated_at` on `carts.updatedAt` with the configured expiry; when `CART_INACTIVE_EXPIRY` changes, the existing index is updated in place (`collMod`) on the next start. The deletion itself is done by MongoDB's TTL monitor inside the database server (Atlas included), not by the backend: once the index exists, expired carts are removed even while the app is stopped, so no scheduled job is needed. The monitor runs about once a minute, so expired carts can live slightly longer than the expiry. The index appears on a database the first time the backend starts against it.

### Languages

Catalog text is stored per language and returned in the language the client asks for:

- The client sends the standard `Accept-Language` header, for example `he`, `ar-SA` or `fr,ar;q=0.9,en;q=0.8`. `AcceptLanguageLocaleResolver` (registered in `WebConfig`, configured from `app.i18n`) parses the raw header with `Locale.LanguageRange.parse` and picks the best supported language with `Locale.lookup`: q-weights are honoured, `q=0` excludes a language, matching is case-insensitive and region tags match by language (`he-IL` resolves to `he`). A missing, blank or malformed header, or one without a supported language, resolves to the fallback language `en`. The server's default locale is never used.
- Every JSON response written by the API carries `Vary: Accept-Language`, so caches keep one copy per language. Responses with a localized body also carry `Content-Language: <resolved language>`. Both headers are set by `ContentLanguageResponseAdvice` (a `ResponseBodyAdvice`). Both are CORS-safelisted, and `Accept-Language` is also in the allowed request headers.
- Response shapes do not change: each localized field is a plain string in the resolved language. When a field has no translation in that language, that field falls back to English; when English is missing too, any stored translation is used; when there is none, the field is `null`. Blank strings count as missing.
- Localized fields: `categories.name`, `categories.description`, `products.name`, `products.description`, `products.images[].alt`, `product_variants.color.name`, `promotions.title`, `promotions.subtitle`, `promotions.imageAlt` and `promotions.ctaLabel`. Slugs, brands, prices, SKUs, sizes, `hexCode`, image URLs and `ctaUrl` are language-neutral.
- Error responses (`application/problem+json`) are English only. They carry `Vary: Accept-Language` but no `Content-Language`, because their text does not depend on the requested language. Errors written by Tomcat itself before Spring MVC handles the request (`ProblemJsonErrorReportValve`) carry neither header.

Stored format: every localized field is an object keyed by language code:

```json
{ "name": { "en": "Classic Oxford Shirt", "he": "חולצת אוקספורד קלאסית", "ar": "قميص أكسفورد كلاسيكي" } }
```

Documents that still store a localized field as a plain string cannot be read and make the endpoint fail with `500 INTERNAL_ERROR`, so an existing database must be re-seeded or migrated to this format (see below).

## Running locally

### Local MongoDB (Docker)

- `docker compose up -d` starts the `clothing-store-mongo` container on **localhost:27017**. `docker compose ps` shows when it is healthy.
- Local connection string: `mongodb://localhost:27017/clothing_store`. The `local` profile uses it. It uses the MongoDB default port, so stop any native `mongod` on 27017 first.
- Sample data comes from `docker/mongo-init/seed.js`. It loads **only on the first start with an empty volume**. To re-seed, run `docker compose down -v && docker compose up -d`. Note that `-v` deletes all local data.
- The seed also adds sample homepage promotions to the `promotions` collection when it is empty. Their banner images are served at `/images/promotions/<name>.svg`.
- The seed tags product images by color when they are not tagged yet, and adds product variants (sizes, colors, stock) to the `product_variants` collection whenever that collection is empty, **even if categories and products already exist**. To add variants to an existing local database without wiping it, run `docker compose exec mongo mongosh --quiet /docker-entrypoint-initdb.d/seed.js`; the catalog and promotion blocks skip themselves when their data is present.
- Sample product and category images are SVG illustrations served by the backend at `/images/catalog/<slug>.svg` (files in `src/main/resources/static/images/catalog/`). The seed stores them as root-relative URLs, which the frontend resolves against `VITE_API_BASE_URL`. Regenerate them with `python3 scripts/generate_catalog_images.py src/main/resources/static/images/catalog /tmp/catalog-sheet.svg`. The script also writes one `<slug>-<color-slug>.svg` per color for the color-tagged products (see `COLOR_ITEMS` in the script).
- Since the localized catalog (SCRUM-43) the seed writes every localized field as `{ en, he, ar }` and gives every variant color a `code`. A local database seeded before that still holds plain strings and must be re-seeded: `docker compose down -v && docker compose up -d`.
- The container has no authentication and binds only to 127.0.0.1, so use it for local development only. Deployed environments use MongoDB Atlas via `MONGODB_URI`.

### Start the API

Always pass the `local` profile:

```bash
docker compose up -d                                        # MongoDB with sample data
./mvnw spring-boot:run -Dspring-boot.run.profiles=local     # API on http://localhost:8080
```

Or run the packaged jar:

```bash
./mvnw package -DskipTests
java -jar target/*.jar --spring.profiles.active=local
```

In IntelliJ IDEA, open the `ClothingStoreBeApplication` run configuration and set **Active profiles** to `local`.

### Local admin login

The seed creates one local administrator in the `users` collection when no user with its email exists:

- email `admin@local.test`
- password `local-admin-pass`

These credentials are for local development only. Sign in with:

```bash
curl -s -X POST http://localhost:8080/api/v1/auth/admin/login \
  -H 'Content-Type: application/json' \
  -d '{"email":"admin@local.test","password":"local-admin-pass"}'
```

and send the returned `accessToken` as `Authorization: Bearer <accessToken>` to `/api/v1/admin/**`. On a local database created before SCRUM-40, add the admin without wiping data: `docker compose exec mongo mongosh --quiet /docker-entrypoint-initdb.d/seed.js`.

When the app is ready it logs `Clothing Store backend started successfully with active profiles: [local]`.

- Swagger UI: http://localhost:8080/swagger-ui.html
- OpenAPI JSON: http://localhost:8080/v3/api-docs

### Tests

```bash
./mvnw verify
```

Integration tests start a throwaway MongoDB with Testcontainers (`@ServiceConnection`). They need a running Docker daemon but no local MongoDB.

Without Docker, run only the unit and slice tests. On Windows, `mvnw.cmd` drops `!` exclusions, so list the test paths instead:

```bash
./mvnw test "-Dtest=**/controller/**/*Test,**/service/**/*Test,**/mapper/**/*Test,**/validation/*Test,**/util/*Test,**/config/*Test,**/exception/**/*Test" -Dsurefire.failIfNoSpecifiedTests=false
```

Classes ending in `IntegrationTests` or `RepositoryTests` need Docker and are not included.

## Code structure

The backend uses a Traditional Layered Architecture under `com.clothingstore.clothing_store_be`:

```text
ClothingStoreBeApplication.java   entry point, logs the startup message
controller/   REST controllers (HTTP only)
service/      business logic
repository/   Spring Data repositories and the @Repository custom fragment
model/        MongoDB documents (Category, Product, ProductVariant, Promotion, Cart, User, CheckoutPayment, Order, MockProviderPayment), payment port values (PaymentRequest, PaymentSession, PaymentEvent), the ProductSort option, the priced cart values the cart mapper reads and the in-memory failed-login counter
dto/          response records, one top-level type per file
mapper/       MapStruct mappers for every document-to-DTO conversion, money formatting and page envelopes
exception/    exceptions, error codes and the global ProblemDetail handler
config/       configuration classes (including SecurityConfig and JwtConfig), the UTC Clock bean and @ConfigurationProperties records
constants/    fixed literals: messages, patterns, sort parameter names
validation/   Bean Validation constraints that check request values against configured limits
```

Inside `controller`, `service`, `repository`, `model`, `dto`, `mapper` and `exception`, classes are grouped in domain sub-packages: `cart/`, `checkout/`, `payment/`, `order/`, `category/`, `product/`, `promotion/`, `auth/` (admin and customer sign-in), `admin/` (protected admin endpoints), `account/` (signed-in customer endpoints), `user/`, plus `common/` for shared types (`PageResponse`, `Money`, `ImageResponse`, `FieldErrorResponse`, `MoneyMapper`, `ErrorCode`, `ResourceNotFoundException`, `ConflictException`, `GlobalExceptionHandler`). Example: `repository/product/ProductRepository`. `config`, `constants` and `validation` stay flat. Tests mirror the same packages.

Conventions: Lombok `@RequiredArgsConstructor` for injection and `@Slf4j` for logging; MapStruct for all mapping; DTOs and documents hold fields only; tunables come from `application.yaml`; no comments in source code.

## API (v1)

The storefront and guest-cart endpoints are public and need no authentication. Endpoints under `/api/v1/admin/**` require an administrator access token (see [Admin authorization](#admin-authorization)) and endpoints under `/api/v1/account/**` require a customer access token (see [Customer accounts](#customer-accounts)).

| Endpoint | Description |
|---|---|
| `POST /api/v1/auth/admin/login` | Public. Signs an administrator in and returns an access token. |
| `GET /api/v1/admin/me` | Admin only. The signed-in administrator `{ id, email, role }`. |
| `GET /api/v1/admin/orders?page=0&size=20&sort=newest&fulfillmentStatus=&fulfillmentMethod=&orderNumber=&createdFrom=&createdTo=` | Admin only. Paginated order summaries. See [Admin order management](#admin-order-management). |
| `GET /api/v1/admin/orders/{orderNumber}` | Admin only. Order details with contact, items, totals, payment reference and `allowedNextStatuses`. |
| `PATCH /api/v1/admin/orders/{orderNumber}/fulfillment-status` | Admin only. Moves the order to the next fulfillment status `{ status, version }`. |
| `GET /api/v1/admin/categories` | Admin only. Every category, active or not, with all languages and product counts. See [Admin catalog management](#admin-catalog-management). |
| `POST /api/v1/admin/categories` | Admin only. Creates a category. `201` with `Location`. |
| `PUT /api/v1/admin/categories/{categoryId}` | Admin only. Updates name, description, image and display order. |
| `PATCH /api/v1/admin/categories/{categoryId}/status` | Admin only. Activates or deactivates a category `{ active }`. |
| `GET /api/v1/admin/products?q=&categoryId=&active=&page=0&size=20` | Admin only. Paginated product summaries, active and inactive, most recently updated first. |
| `GET /api/v1/admin/products/{productId}` | Admin only. Product details with every language and all variants and their stock. |
| `POST /api/v1/admin/products` | Admin only. Creates an inactive product. `201` with `Location`. |
| `PUT /api/v1/admin/products/{productId}` | Admin only. Updates the product information. |
| `PATCH /api/v1/admin/products/{productId}/status` | Admin only. Activates or deactivates a product `{ active }`. |
| `POST /api/v1/admin/products/{productId}/variants` | Admin only. Adds a variant (SKU, size, color, initial stock). `201` with `Location`. |
| `PUT /api/v1/admin/products/{productId}/variants/{variantId}` | Admin only. Updates SKU, size, color and display order (never the stock). |
| `PATCH /api/v1/admin/products/{productId}/variants/{variantId}/status` | Admin only. Activates or deactivates a variant `{ active }`. |
| `PUT /api/v1/admin/products/{productId}/variants/{variantId}/stock` | Admin only. Sets the stock `{ stockQuantity, expectedStockQuantity }` if it has not changed meanwhile. |
| `POST /api/v1/auth/customer/register` | Public. Creates a customer account and signs it in. `201` with an access token. |
| `POST /api/v1/auth/customer/login` | Public. Signs a customer in and returns an access token. |
| `GET /api/v1/account/me` | Customer only. `{ fullName, email, phone }`. |
| `GET /api/v1/account/orders?page=0&size=20` | Customer only. The customer's orders, newest first. |
| `GET /api/v1/account/orders/{orderNumber}` | Customer only. One of the customer's orders, same body as `GET /api/v1/orders/{orderNumber}`. |
| `GET /api/v1/categories` | Active categories, sorted by `displayOrder` and then the stored `name` object (English first) |
| `GET /api/v1/categories/{slug}` | One active category. Returns 404 `CATEGORY_NOT_FOUND` if missing or inactive, and 400 `VALIDATION_ERROR` (field `slug`) if the slug is malformed. |
| `GET /api/v1/products?category=&featured=&q=&minPrice=&maxPrice=&sizes=&colors=&page=0&size=20&sort=newest` | Paginated active product cards. `page` is 0..`max-page` (10000) and `size` is 1..`max-page-size` (50), with `size` defaulting to `default-page-size` (20). The search and filter parameters are described in [Product search and filters](#product-search-and-filters). `sort` is one of `newest`, `name`, `price_asc`, `price_desc`; `price_asc` and `price_desc` sort by the displayed price (`salePrice` when set, otherwise `basePrice`), then by id; `name` sorts by the name in the resolved language (`name.<lang>`), then by the English name for products without that translation, then by id. MongoDB's default binary string order is used, and products without a translation in the resolved language sort first. A malformed `category` returns 400 `VALIDATION_ERROR` (field `category`) and an unknown or inactive one returns 404 `CATEGORY_NOT_FOUND`. |
| `GET /api/v1/products/filters?category=&q=` | Filter options (sizes, colors, displayed-price range) for the active products matching `category` and `q`. See [Product search and filters](#product-search-and-filters). |
| `GET /api/v1/products/{slug}` | Details of one active product, including its active `variants`. Sent with `Cache-Control: no-store`. Returns 404 `PRODUCT_NOT_FOUND` if missing or inactive, and 400 `VALIDATION_ERROR` (field `slug`) if the slug is malformed. |
| `GET /api/v1/promotions` | Homepage promotions that are live right now, sorted by `displayOrder` and then the stored `title` object. Always returns 200 with a JSON array, which is `[]` when there are none. |
| `POST /api/v1/cart` | Creates an empty guest cart. `201`, `Location: /api/v1/cart`, body is the cart with its new `id`. |
| `GET /api/v1/cart` | The cart named by the `X-Cart-Id` header, with current prices, availability and subtotal. |
| `POST /api/v1/cart/items` | Adds `{ variantId, quantity }` to the cart. |
| `PATCH /api/v1/cart/items/{variantId}` | Sets the line quantity to `{ quantity }`. |
| `DELETE /api/v1/cart/items/{variantId}` | Removes the line. |
| `GET /api/v1/checkout/options` | Enabled fulfillment methods with fees, the currency and the active payment provider. |
| `POST /api/v1/checkout/quote` | Prices the cart (`X-Cart-Id`) for `{ fulfillmentMethod }`. |
| `POST /api/v1/checkout/payments` | Starts a payment for the cart (`X-Cart-Id`). `201`, returns `paymentId`, `accessToken` and `redirectUrl`. An optional customer `Authorization: Bearer` token links the order to the customer. |
| `GET /api/v1/checkout/payments/{paymentId}` | Payment status (`X-Checkout-Token`). |
| `GET /api/v1/orders/{orderNumber}` | A paid order (`X-Order-Token`). |
| `POST /api/v1/payments/webhooks` | Provider webhook, verified by the active `PaymentGateway`. |
| `GET /api/v1/payments/mock/{providerPaymentId}`, `POST .../complete` | Simulated provider page. Only when `PAYMENT_PROVIDER=mock`; otherwise 404. |

All endpoints accept `Accept-Language` and answer with `Vary: Accept-Language`; successful responses also carry `Content-Language` (see [Languages](#languages)).

Money is returned as `{ "amount": "49.90", "currency": "ILS" }`. Errors use RFC 9457 problem details (`application/problem+json`) with `type`, `title`, `status`, `detail` and a stable `code`. The codes are:

- Domain: `CATEGORY_NOT_FOUND`, `PRODUCT_NOT_FOUND`, `CART_NOT_FOUND`, `CART_ITEM_NOT_FOUND`, `VARIANT_UNAVAILABLE`, `INSUFFICIENT_STOCK`, `CART_ITEM_LIMIT_EXCEEDED`, `CART_CONFLICT`, `CART_EMPTY` (409), `CHECKOUT_ITEMS_UNAVAILABLE` (409), `CHECKOUT_TOTAL_CHANGED` (409), `PAYMENT_NOT_FOUND` (404), `PAYMENT_EXPIRED` (409), `ORDER_NOT_FOUND` (404), `EMAIL_ALREADY_REGISTERED` (409), `CATEGORY_SLUG_EXISTS` (409), `CATEGORY_HAS_ACTIVE_PRODUCTS` (409), `PRODUCT_SLUG_EXISTS` (409), `PRODUCT_NOT_ACTIVATABLE` (409), `VARIANT_NOT_FOUND` (404), `VARIANT_ALREADY_EXISTS` (409), `SKU_EXISTS` (409), `STOCK_CONFLICT` (409).
- Security: `AUTHENTICATION_REQUIRED` (401), `ACCESS_DENIED` (403), `INVALID_CREDENTIALS` (401), `TOO_MANY_LOGIN_ATTEMPTS` (429), `INVALID_PAYMENT_SIGNATURE` (401, webhook signature check failed).
- Request and framework: `VALIDATION_ERROR` (also returned, with an empty `errors` list, when Spring Security's request firewall rejects a URL, for example a path containing an encoded `.`, `%`, line feed or carriage return), `ROUTE_NOT_FOUND` (404), `METHOD_NOT_ALLOWED` (405), `NOT_ACCEPTABLE` (406), `UNSUPPORTED_MEDIA_TYPE` (415).
- Server: `INTERNAL_ERROR` (500) and `SERVICE_UNAVAILABLE` (503 when MongoDB is unreachable).

Validation errors also include `errors: [{ field, message }]`.

Input formats:

- Category and product slugs (path and the `category` filter) must be lowercase kebab-case (`^[a-z0-9]+(-[a-z0-9]+)*$`) of at most `app.catalog.slug.max-length` (200) characters. A malformed slug is rejected with 400 `VALIDATION_ERROR` on field `slug` or `category`, without a database query. A well-formed slug that does not exist returns 404 `CATEGORY_NOT_FOUND` or `PRODUCT_NOT_FOUND`.
- Variant ids are 24-character hexadecimal MongoDB ids.

### Product search and filters

`GET /api/v1/products` accepts these optional parameters on top of `category`, `featured`, `page`, `size` and `sort`. Different parameters combine with AND.

| Parameter | Format | Behaviour |
|---|---|---|
| `q` | text, at most `app.catalog.search.max-query-length` (100) characters after trimming | Case-insensitive "contains" match on the product name in every supported language (`name.he`, `name.en`, `name.ar`) and on `brand`. The text is matched literally, so `.*`, `(` or `\|` are ordinary characters. Blank means no search. |
| `minPrice`, `maxPrice` | decimal, 0..99999999.99 | Inclusive bounds on the displayed price (`salePrice` when set, otherwise `basePrice`). `minPrice` greater than `maxPrice` returns 400 on field `minPrice`. |
| `sizes` | repeated: `sizes=M&sizes=L` | Exact sizes, any of them. At most `app.catalog.filters.max-selected-values` (20) values of at most 20 characters. A single value with commas (`sizes=M,L`) is split by Spring into separate values. |
| `colors` | repeated: `colors=navy&colors=black` | Color codes, any of them, lowercase kebab-case of at most 50 characters, same maximum count. |

`sizes` and `colors` only match active variants with `stockQuantity > 0`; when both are given, one variant must have a selected size and a selected color. Search uses an escaped regular expression rather than a `$text` index, because a text index cannot match part of a word and handles Hebrew and Arabic poorly; it scans the active products, which is fine for the current catalog size.

`GET /api/v1/products/filters?category=&q=` returns the options for the active products matching `category` and `q` (the other filters are ignored):

```json
{ "sizes": ["S", "M", "L"], "colors": [{ "code": "navy", "name": "Navy", "hexCode": "#1F2A44" }], "priceRange": { "min": { "amount": "19.90", "currency": "ILS" }, "max": { "amount": "189.00", "currency": "ILS" } } }
```

Sizes and colors come from active in-stock variants; products without sizes are ignored for `sizes`. Sizes follow `app.catalog.filters.size-order` (`XS, S, M, L, XL, XXL`), then numeric sizes ascending, then the rest alphabetically. Colors are localized with the usual fallback and sorted by localized name. `priceRange` is `null` when nothing matches. A malformed `category` or a too-long `q` returns 400 and an unknown category returns 404 `CATEGORY_NOT_FOUND`.

### Product details and variants

`GET /api/v1/products/{slug}` returns the product details followed by a `variants` array (never null, `[]` when the product has no active variants):

```json
{ "id": "...", "slug": "men-classic-oxford-shirt", "name": "חולצת אוקספורד קלאסית", "description": "...", "brand": "Northline", "images": [ { "url": "/images/catalog/men-classic-oxford-shirt-light-blue.svg", "alt": "חולצת אוקספורד בתכלת על קולב", "color": "light-blue" } ], "price": { "amount": "49.90", "currency": "ILS" }, "salePrice": null, "category": { "slug": "men", "name": "גברים" },
  "variants": [ { "id": "...", "size": "S", "color": { "code": "light-blue", "name": "תכלת", "hexCode": "#9DB9D8" }, "available": true } ] }
```

(Example for `Accept-Language: he`.)

- Only variants with `active: true` are returned, ordered by `displayOrder` ascending and then `_id`.
- `size` is null for products without sizes (for example sunglasses). `color` is null for products without colors, and `color.hexCode` is null when a color has no single swatch (for example "Floral print").
- `color.code` is a stable, language-neutral kebab-case id (`light-blue`, `tortoiseshell`); `color.name` is the localized display name. Use `code` to compare colors and to match images, never `name`.
- Availability rule: `available` is `true` only when `stockQuantity > 0`. The stock count itself, the `sku`, `active` and `displayOrder` are never exposed by the API.
- The response carries `Cache-Control: no-store` so browsers and proxies never show stale availability.

Product images and colors:

- Each item in the details `images` array is `{ url, alt, color }`. `color` is null for untagged images; otherwise it equals, as an exact string, the `color.code` of one of the product's variants. `alt` is localized. Images keep their stored order, and the first image is the product's default image.
- In MongoDB, `products.images[]` items are `{ url, alt: { en, he, ar }, color }`, and `color` (a color code) is optional. Documents written before color tagging have no `color` field, which maps to null.
- Product cards (`GET /api/v1/products`) are unchanged: `primaryImage` is `{ url, alt }`, built from the first image, with no `color`.
- Gallery rule for the frontend: when a color is selected, show that color's images plus the untagged images. If no image is tagged with the selected color, show all images.
- The seed tags the images of the seven two-color products that have artwork (`men-classic-oxford-shirt`, `men-slim-chino-trousers`, `women-cable-knit-sweater`, `women-ribbed-tank-top`, `shoes-running-trainers`, `acc-wool-beanie`, `acc-classic-sunglasses`), using one image per color at `/images/catalog/<slug>-<color-code>.svg`. The first image is the color that comes first in the variants' `displayOrder`. On an existing database, the seed sets these images only for products that have no color-tagged image yet, so running it again changes nothing.

Variants live in the `product_variants` collection:

| Field | Type | Notes |
|---|---|---|
| `_id` | ObjectId | returned as `id` |
| `productId` | ObjectId | references `products._id` |
| `sku` | string | unique, for example `MEN-OXF-BLU-M`; not returned |
| `size` | string or null | for example `S`..`XXL` for apparel, `40`..`45` for shoes |
| `color` | object or null | `{ code, name: { en, he, ar }, hexCode }`; `code` is kebab-case of the English name, `hexCode` may be null |
| `stockQuantity` | int | not returned; drives `available` |
| `active` | bool | `false` hides the variant |
| `displayOrder` | int | ascending sort key; the seed uses `sizeIndex * 10 + colorIndex` so sizes list in size order |
| `createdAt`, `updatedAt` | date | not returned by the API |

Indexes: `uk_product_variants_sku` (unique) on `{ sku: 1 }`, `uk_product_variants_product_size_color` (unique) on `{ productId: 1, size: 1, "color.code": 1 }` and `ix_product_variants_product_active_order` on `{ productId: 1, active: 1, displayOrder: 1 }`.

Seed data notes: apparel uses sizes S, M, L, XL, XXL with one or two colors and some undefined size/color combinations; shoes use EU sizes 40 to 45; `shoes-canvas-slip-ons` has every variant out of stock; `MEN-CHN-NVY-XXL` is an inactive variant; `acc-classic-sunglasses` and `acc-wool-beanie` are color-only; `acc-leather-belt` is size-only (S, M, L with no color); `acc-silk-scarf` and `acc-canvas-tote-bag` have a single variant with no size and no color.

### Promotions

`GET /api/v1/promotions` takes no parameters and returns an array of:

```json
{ "id": "...", "title": "New season arrivals", "subtitle": "... or null", "imageUrl": "/images/promotions/new-season.svg", "imageAlt": "...", "ctaLabel": "Shop women", "ctaUrl": "/categories/women" }
```

With `Accept-Language: he` the same promotion returns `"title": "חדשים לעונה"` and `"ctaLabel": "לקולקציית הנשים"`.

A promotion is returned only when `active` is `true`, `startsAt` is missing/null or not after the current time, and `endsAt` is missing/null or after the current time (`endsAt` is exclusive). The schedule window is applied in the MongoDB query, using the UTC time from the application `Clock` bean.

Call-to-action rule: `ctaUrl` is returned only when it is an internal path that matches `^/(?![/\\])[^\s\p{Cntrl}]*$`. That means it starts with a single `/`, not with `//` or `/\`, and contains no whitespace or control characters. Anything else, such as `https://...`, `//evil.com` or `javascript:...`, returns both `ctaUrl` and `ctaLabel` as `null`. A `ctaLabel` with no non-blank translation in any language also returns both as `null`; otherwise the label falls back to English like every localized field. The frontend should render a CTA only when both are present.

Promotions live in the `promotions` collection:

| Field | Type | Notes |
|---|---|---|
| `_id` | ObjectId | returned as `id` |
| `title` | localized object | required, `{ en, he, ar }` |
| `subtitle` | localized object or null | |
| `imageUrl` | string | root-relative like `/images/promotions/<name>.svg`, or an absolute URL |
| `imageAlt` | localized object | alt text for the banner image |
| `ctaLabel` | localized object or null | |
| `ctaUrl` | string or null | internal path only (see the rule above) |
| `displayOrder` | int | ascending sort key, then `title` |
| `active` | bool | `false` hides the promotion |
| `startsAt` | date or null | shown from this moment (inclusive) |
| `endsAt` | date or null | hidden from this moment (exclusive) |
| `createdAt`, `updatedAt` | date | not returned by the API |

Index: `ix_promotions_active_order` on `{ active: 1, displayOrder: 1 }`.

There is no admin API for promotions yet. An administrator manages them directly in MongoDB (for example with `mongosh` or Atlas Data Explorer). Banner images are served by the backend from `src/main/resources/static/images/promotions/`. The local seed adds two active promotions and one inactive promotion. It runs only on an empty volume, so run `docker compose down -v && docker compose up -d` to re-seed.

### Guest cart

The cart is identified by the `X-Cart-Id` request header. `POST /api/v1/cart` generates a random UUID (`UUID.randomUUID()`, backed by `SecureRandom`) and returns it as `id`. The frontend stores it and sends it on every other cart request. There is no cookie. Treat the id like a bearer token: anyone who has it can read and change the cart, so the backend never logs it.

Cart responses carry `Cache-Control: no-store` and have this shape:

```json
{ "id": "3f2b8c1e-9a4d-4e7b-8c2a-1d5e6f7a8b9c", "itemCount": 3, "subtotal": { "amount": "120.00", "currency": "ILS" }, "maxItemQuantity": 10,
  "items": [ { "variantId": "...", "productId": "...", "productSlug": "men-classic-oxford-shirt", "productName": "Classic Oxford Shirt",
    "image": { "url": "/images/catalog/men-classic-oxford-shirt-light-blue.svg", "alt": "..." }, "size": "M", "color": { "code": "light-blue", "name": "Light blue", "hexCode": "#9DB9D8" },
    "quantity": 3, "unitPrice": { "amount": "40.00", "currency": "ILS" }, "originalPrice": { "amount": "49.90", "currency": "ILS" },
    "lineTotal": { "amount": "120.00", "currency": "ILS" }, "status": "AVAILABLE", "priceChanged": false } ] }
```

Rules:

- Prices always come from the catalog. Unknown JSON fields such as a client `price` or `total` are ignored.
- `unitPrice` is `salePrice` when set, otherwise `basePrice`. `originalPrice` is `basePrice` when the product is on sale, otherwise `null`. `lineTotal` is `unitPrice × quantity`. Amounts have 2 decimals, rounded half up.
- `status` is `UNAVAILABLE` when the product is missing or inactive, the variant is missing or inactive, or its stock is 0 or less; `INSUFFICIENT_STOCK` when stock is positive but below the line quantity; otherwise `AVAILABLE`.
- `subtotal` is the sum of `lineTotal` over lines that are not `UNAVAILABLE`, and is `"0.00"` for an empty cart. `itemCount` is the sum of quantities over all lines.
- `priceChanged` is `true` when the current `unitPrice` differs from the price saved when the line was created or its quantity last changed.
- Items are ordered by the time they were first added. Adding a variant that is already in the cart increases the quantity of that line.
- `productSlug`, `productName`, `image`, `unitPrice`, `originalPrice` and `lineTotal` are `null` when the product no longer exists; `size` and `color` are `null` when the variant no longer exists (or has no size or color).
- `productName`, `image.alt` and `color.name` are localized like the catalog.
- `image` is the first product image tagged with the variant color code, else the first untagged image, else the first image, else `null`.
- Stock is checked but never reserved or decremented, and stock counts are never returned.

Errors:

| Status | `code` | When |
|---|---|---|
| 400 | `VALIDATION_ERROR` | `X-Cart-Id` header missing (`field: "X-Cart-Id"`), `variantId` missing or not a 24-character hexadecimal id (`must be a valid product variant id`), `quantity` missing or not a JSON integer (`1.5`, `"2"` and `true` are rejected), `quantity` below 1 or above `CART_MAX_ITEM_QUANTITY`, malformed JSON. Range errors on `quantity` carry the message `Quantity must be between 1 and <max>.` with the configured maximum filled in, so the frontend can show it as is; type errors carry `must be a valid integer`. |
| 404 | `CART_NOT_FOUND` | Cart id unknown, expired or not a UUID (the same response for all three) |
| 404 | `CART_ITEM_NOT_FOUND` | `PATCH`/`DELETE` of a variant that is not in the cart, or whose path id is malformed |
| 409 | `VARIANT_UNAVAILABLE` | Add or `PATCH` of a well-formed variant id that is unknown, inactive, out of stock or whose product is missing or inactive |
| 409 | `CART_ITEM_LIMIT_EXCEEDED` | Adding would take the line above `CART_MAX_ITEM_QUANTITY`; the problem has a `maxItemQuantity` property |
| 409 | `INSUFFICIENT_STOCK` | The resulting quantity is above the variant stock |
| 409 | `CART_CONFLICT` | The cart was changed by another request at the same time (optimistic locking); reload and retry |

Carts live in the `carts` collection:

| Field | Type | Notes |
|---|---|---|
| `_id` | string | random UUID, returned as `id` |
| `items[]` | array | `{ productId: ObjectId, variantId: ObjectId, quantity: int, unitPriceSnapshot: Decimal128, addedAt: date }` |
| `createdAt`, `updatedAt` | date | every write updates `updatedAt` |
| `version` | long | optimistic locking |

Index: `ttl_carts_updated_at` on `{ updatedAt: 1 }` with `expireAfterSeconds` from `CART_INACTIVE_EXPIRY`.

CORS: `/api/v1/cart/**` allows `GET`, `HEAD`, `POST`, `PATCH`, `DELETE` and `OPTIONS`; the rest of `/api/**` stays read-only (`GET`, `HEAD`, `OPTIONS`). Both allow only the `Content-Type`, `Accept`, `Accept-Language` and `X-Cart-Id` request headers, the configured origins, and no credentials. `/api/v1/auth/**` (`POST`, `OPTIONS`) allows `Content-Type`, `Accept` and `Accept-Language`; the login request never carries a token. `/api/v1/admin/**` (`GET`, `HEAD`, `POST`, `PUT`, `PATCH`, `DELETE`, `OPTIONS`) allows `Content-Type`, `Accept`, `Accept-Language` and `Authorization`; `/api/v1/account/**` (`GET`, `HEAD`, `OPTIONS`) allows the same headers. All accept the configured origins only and no credentials. `Authorization` is allowed **only** on `/api/v1/admin/**`, `/api/v1/account/**` and `/api/v1/checkout/**`, so the frontend must attach the token only to those requests; otherwise the browser blocks the public or login request after the preflight.

## Checkout and payment

Guest checkout turns a cart into a paid order. The browser never sends card data to this API: it is redirected to the payment provider, and the order is created only after the backend has a trusted confirmation (a verified webhook plus a server-to-server check of the status, amount and currency).

### Flow

1. `GET /api/v1/checkout/options` lists the enabled methods: `[{ method: "DELIVERY" | "PICKUP", fee: Money, instructions: string | null }]`, plus `currency` and `paymentProvider`. Delivery costs `CHECKOUT_DELIVERY_FEE`; pickup is free and carries the localized pickup instructions.
2. `POST /api/v1/checkout/quote` with `X-Cart-Id` and `{ "fulfillmentMethod": "DELIVERY" }` returns `{ items, subtotal, deliveryFee, total, canPay }`. Prices and stock are the current catalog values, computed exactly like the cart. Each item has the same fields and types as a cart line: `variantId`, `productId`, `productSlug`, `productName`, `image { url, alt }`, `size`, `color { code, name, hexCode }`, `quantity`, `unitPrice`, `originalPrice`, `lineTotal`, `status` (`AVAILABLE`, `INSUFFICIENT_STOCK`, `UNAVAILABLE`) and `priceChanged`. `total = subtotal + deliveryFee`; `canPay` is `true` only when every line is `AVAILABLE`.
3. `POST /api/v1/checkout/payments` with `X-Cart-Id` and
   ```json
   { "contact": { "fullName": "Dana Levi", "email": "dana@example.com", "phone": "+972 50-123-4567" },
     "fulfillmentMethod": "DELIVERY",
     "address": { "city": "Haifa", "street": "Herzl", "houseNumber": "12", "apartment": "4", "postalCode": "3303112", "notes": "Ring twice" },
     "expectedTotal": { "amount": "109.80", "currency": "ILS" } }
   ```
   Optionally with `Authorization: Bearer <customer access token>`: the payment and the order it becomes are then linked to that customer (`customerId`) and the order appears in `GET /api/v1/account/orders`. The contact snapshot from the body is stored either way. Without the header this is a guest checkout exactly as before. A malformed, expired or revoked token gets `401 AUTHENTICATION_REQUIRED` and a token of a non-customer account (an admin) gets `403 ACCESS_DENIED`; no payment is started in either case. The request
   re-prices the cart, re-checks stock, compares `expectedTotal` with the server total, stores a `checkout_payments` document with snapshots of the contact, fulfillment and items, and asks the provider for a payment. Response `201` with `Location: /api/v1/checkout/payments/{paymentId}`:
   `{ paymentId, accessToken, status: "PENDING", redirectUrl, expiresAt }`. The frontend keeps `accessToken` (for example in `sessionStorage`) and sends the browser to `redirectUrl`.
4. The provider returns the browser to `{PAYMENT_RETURN_BASE_URL}/checkout/result/{paymentId}`. That redirect proves nothing; the result page polls `GET /api/v1/checkout/payments/{paymentId}` with `X-Checkout-Token: <accessToken>` and gets `{ status, orderNumber, orderAccessToken }`. `status` is `PENDING`, `SUCCEEDED`, `FAILED`, `CANCELLED`, `EXPIRED` or `REFUNDED`. `orderNumber` and `orderAccessToken` are set only when `SUCCEEDED`.
5. `GET /api/v1/orders/{orderNumber}` with `X-Order-Token: <orderAccessToken>` returns `{ orderNumber, createdAt, items, subtotal, deliveryFee, total, fulfillment: { method, address | null, pickupInstructions | null }, contactName, paymentStatus: "PAID" }`. Order items have the cart-line fields without `status`, `priceChanged` and `originalPrice`. Names, image alt texts, color names and pickup instructions come from the snapshot taken at payment start and are localized with `Accept-Language`.

All checkout, payment and order responses carry `Cache-Control: no-store`.

### Validation and errors

| Status | `code` | When |
|---|---|---|
| 400 | `VALIDATION_ERROR` | Missing `X-Cart-Id`, `X-Checkout-Token` or `X-Order-Token`; malformed body; `fulfillmentMethod` missing, unknown or disabled (`must be one of: DELIVERY, PICKUP` listing the enabled ones); `contact.fullName` blank or not 2..100 characters; `contact.email` blank, malformed or over 254 characters; `contact.phone` not matching `^\+?[0-9 ()-]{7,20}$`; `address` missing for `DELIVERY` (`field: "address"`); `address.city` (≤100), `address.street` (≤150), `address.houseNumber` (≤20) blank or too long; `address.apartment` over 20; `address.postalCode` not `^[0-9A-Za-z -]{3,10}$`; `address.notes` over 500; `expectedTotal.amount` not a decimal with exactly 2 fraction digits or `expectedTotal.currency` not 3 capital letters. Every invalid field is listed in `errors`. An address sent with `PICKUP` must still be well-formed but is not stored. |
| 404 | `CART_NOT_FOUND` | Unknown, expired or malformed cart id |
| 404 | `PAYMENT_NOT_FOUND` | Unknown or malformed payment id, or a wrong `X-Checkout-Token` (the same response for all) |
| 404 | `ORDER_NOT_FOUND` | Unknown order number or a wrong `X-Order-Token` |
| 409 | `CART_EMPTY` | The cart has no lines |
| 409 | `CHECKOUT_ITEMS_UNAVAILABLE` | A line is not `AVAILABLE`; the problem has `items: [{ variantId, status }]` |
| 409 | `CHECKOUT_TOTAL_CHANGED` | `expectedTotal` differs from the server total (amount or currency); the problem has `total: Money`. Show the new total and let the customer confirm again. |
| 409 | `PAYMENT_EXPIRED` | Mock provider only: completing a payment after `expiresAt` |
| 401 | `INVALID_PAYMENT_SIGNATURE` | Webhook with a missing or wrong signature, or a signed body that is not a valid event |

### Confirmation, stock and idempotency

`PaymentConfirmationService` applies every provider outcome, whether it arrives as a webhook or is discovered while polling:

- The `checkout_payments` document is claimed atomically (`findAndModify` on `status: PENDING`): `PENDING → CONFIRMING` for success, `PENDING → FAILED` or `PENDING → CANCELLED` otherwise. If it is no longer `PENDING`, the event is a duplicate and is acknowledged with `200` and no effect. Events for unknown provider payments are logged and acknowledged.
- For success the provider payment is read again server to server (`PaymentGateway.fetchPaymentDetails`). It is confirmed only when the provider status is `SUCCEEDED` **and** the provider amount equals the checkout `total` (numerically, so `120` equals `120.00`) **and** the currency is the same. Otherwise no order is created, the payment goes back to `PENDING` and a WARN with the ids is logged.
- A `SUCCEEDED` outcome for a payment that is already `EXPIRED`, `FAILED` or `CANCELLED` (a late success) is checked with the provider; if the provider confirms it, the payment is refunded and moved to `REFUNDED` with a conditional update. No order is created. The refund is requested before the status change so that a failed refund leaves the status unchanged and the next webhook delivery retries it.
- Stock is then decremented per line with a conditional update (`stockQuantity >= quantity` and `active: true`, `$inc: -quantity`). If any line cannot be decremented, the lines already decremented are restored, the payment is refunded through the provider and marked `REFUNDED`, and no order is created. If the refund call itself fails, the payment goes back to `PENDING` (not left in `CONFIRMING`) and the error is propagated, so the provider's webhook retry or the next status poll runs the confirmation again; if stock was replenished in between, that retry creates the order instead.
- If creating the order fails, the reserved stock is released, the payment goes back to `PENDING`, an ERROR with the ids is logged and the error is propagated. If recording the success fails after the order exists, the payment also goes back to `PENDING` (stock stays reserved); the retry finds the existing order and completes the payment, but then without an `orderAccessToken` (see limitations).
- Errors propagated this way make `POST /api/v1/payments/webhooks` answer `500 INTERNAL_ERROR`, so the provider retries the delivery. A poll that hits such an error also answers `500`; polling again retries.
- Otherwise an `orders` document is inserted. Its unique index on `checkoutPaymentId` guarantees one order per payment. The payment becomes `SUCCEEDED` with `orderId`, `orderNumber` and `orderAccessToken`, and the cart is deleted.
- Failed and cancelled payments leave the cart and stock untouched, so the customer can try again.
- `GET /checkout/payments/{id}` on a `PENDING` payment first asks the provider for its status and applies a final one through the same service, which covers a missed webhook. Only if the payment is still `PENDING` afterwards and past `expiresAt` is it marked `EXPIRED`. So a payment that succeeded at the provider just before expiry becomes an order, not `EXPIRED`. `CONFIRMING` is reported as `PENDING`.
- The webhook body is read as raw bytes; the signature is computed over exactly those bytes and the event is parsed from the same bytes.

Order numbers look like `CS-20261204-K7M2QX`: the UTC date plus 6 random characters from `ABCDEFGHJKLMNPQRSTUVWXYZ23456789` (no `0`, `O`, `1`, `I`). A collision is retried up to `ORDER_NUMBER_MAX_ATTEMPTS` times.

Known limitations:

- MongoDB multi-document transactions are not used (local MongoDB is a standalone server). If the process stops between the claim and the end of confirmation, the payment stays `CONFIRMING` and needs manual follow-up.
- There is no scheduled reconciler. A payment left in `CONFIRMING` by a crash, or `PENDING` after a failed confirmation, is only retried when the provider redelivers the webhook or the customer polls again.
- A payment whose provider amount does not match stays `PENDING` until it expires; it is neither confirmed nor refunded automatically.
- Webhook timestamps are not checked against a tolerance window and event ids are not deduplicated beyond the status claim.
- Amounts in order responses use the current `STORE_CURRENCY`; the currency stored on the order is not used for formatting.

### Access tokens

`accessToken` (checkout) and `orderAccessToken` (order) are 32 random bytes from `SecureRandom`, base64url-encoded without padding. Only their SHA-256 hashes are stored (`checkout_payments.accessTokenHash`, `orders.accessTokenHash`) and compared in constant time. Exception: the plain `orderAccessToken` is also kept on the `checkout_payments` document so that every later poll can return it to the guest who already holds the checkout token. It has the same sensitivity as that checkout token. Tokens are never logged.

### Payment provider port

Checkout and order code depend only on `service/payment/PaymentGateway`:

```java
String providerName();
PaymentSession createPayment(PaymentRequest request);              // checkoutPaymentId, amount, currency, returnUrl, expiresAt -> providerPaymentId, redirectUrl
PaymentEvent verifyWebhook(byte[] rawPayload, Map<String, String> headers);   // throws InvalidPaymentSignatureException
Optional<ProviderPaymentDetails> fetchPaymentDetails(String providerPaymentId); // { status, amount, currency }; empty when unknown
void refundPayment(String providerPaymentId);
```

`PaymentEvent` is `{ eventId, providerPaymentId, outcome: SUCCEEDED | FAILED | CANCELLED, occurredAt }`. `ProviderPaymentDetails.status` is `PENDING`, `SUCCEEDED`, `FAILED`, `CANCELLED` or `REFUNDED`. Exactly one adapter is active, chosen by `PAYMENT_PROVIDER`.

**Mock provider** (`MockPaymentGateway`, active when `PAYMENT_PROVIDER=mock`): keeps its own state in `mock_provider_payments` (`_id` = `mock_<32 hex>`, `checkoutPaymentId`, `amount`, `currency`, `status`, `returnUrl`, `expiresAt`, timestamps). `redirectUrl` is `{PAYMENT_RETURN_BASE_URL}/checkout/mock-payment/{providerPaymentId}`, a storefront page that shows the amount from `GET /api/v1/payments/mock/{providerPaymentId}` and offers Pay, Fail and Cancel buttons that call `POST /api/v1/payments/mock/{providerPaymentId}/complete` with `{ "outcome": "SUCCEEDED" | "FAILED" | "CANCELLED" }`. Completion updates the mock state, builds the JSON event, signs it with HMAC-SHA256 over the raw body (lowercase hex in `X-Mock-Signature`) and hands it in-process to the same `PaymentWebhookService` that `POST /api/v1/payments/webhooks` uses. It returns `{ returnUrl }` (`{PAYMENT_RETURN_BASE_URL}/checkout/result/{paymentId}`). Completing again returns the same `returnUrl` without a second effect. The mock controller and services exist only when the mock provider is active; with any other provider these URLs return 404.

### Adding a real provider

1. Implement `PaymentGateway` in a new `service/payment/<Name>PaymentGateway` annotated `@Service` and `@ConditionalOnProperty(name = "app.payment.provider", havingValue = "<name>")`. `providerName()` returns `<name>`.
2. `createPayment` creates the provider's hosted payment (amount, currency, `returnUrl` as the success/cancel URL, `checkoutPaymentId` as the merchant reference, `expiresAt` as the session expiry) and returns the provider payment id and hosted page URL.
3. `verifyWebhook` checks the provider signature over the raw body bytes and headers exactly as the provider documents it (never over re-serialized JSON) and maps the event to `PaymentEvent`; throw `InvalidPaymentSignatureException` on any failure. `fetchPaymentDetails` calls the provider API and must return the **captured amount and currency** as the provider reports them, because confirmation compares them with the checkout total; return empty for an unknown payment. `refundPayment` must be idempotent (for example, pass `providerPaymentId` as the provider's idempotency key), because a refund can be retried after a failure or by concurrent deliveries.
4. Add the provider's keys under `app.payment.<name>` in `application.yaml`, bound to environment variables (for example `${PAYMENT_<NAME>_SECRET_KEY}` and `${PAYMENT_<NAME>_WEBHOOK_SECRET}`), with a `@ConfigurationProperties` record. Never put the values in YAML; set them on the deployment.
5. Register `https://<api-host>/api/v1/payments/webhooks` as the webhook URL at the provider, make sure the provider retries deliveries that get a `5xx`, and set `PAYMENT_PROVIDER=<name>` in the environment (it overrides the `mock` value in the profile files).

No checkout, order or controller code changes.

### Collections

- `checkout_payments`: `_id` (UUID string), `cartId`, `customerId` (ObjectId of the signed-in customer; absent for guest checkout), `status` (`PENDING`, `CONFIRMING`, `SUCCEEDED`, `FAILED`, `CANCELLED`, `EXPIRED`, `REFUNDED`), `provider`, `providerPaymentId` (unique index `uk_checkout_payments_provider_payment_id`), `redirectUrl`, `accessTokenHash`, `contact`, `fulfillment { method, address, fee, pickupInstructions }`, `items[] { productId, variantId, sku, productName{lang}, productSlug, image, size, color, quantity, unitPrice, lineTotal }`, `subtotal`, `deliveryFee`, `total` (Decimal128), `currency`, `expiresAt`, `orderId`, `orderNumber`, `orderAccessToken`, `createdAt`, `updatedAt`, `version`.
- `orders`: `_id`, `orderNumber` (unique `uk_orders_order_number`), `checkoutPaymentId` (unique `uk_orders_checkout_payment_id`), `customerId` (ObjectId copied from the payment; absent for guest orders; compound index `ix_orders_customer_id_created_at_id` on `{ customerId: 1, createdAt: -1, _id: -1 }` for the order history), `contact`, `fulfillment`, `items`, `subtotal`, `discountTotal` (`0.00`), `deliveryFee`, `total`, `currency`, `paymentStatus` (`PAID`), `fulfillmentStatus` (`NEW`, `PROCESSING`, `SHIPPED`, `DELIVERED`, `READY_FOR_PICKUP`, `PICKED_UP`; new orders start as `NEW`), `provider`, `providerPaymentId`, `accessTokenHash`, `createdAt`, `updatedAt`, `version`. Indexes for the admin list: `ix_orders_created_at_id` `{ createdAt: -1, _id: -1 }` and `ix_orders_fulfillment_status_created_at` `{ fulfillmentStatus: 1, createdAt: -1 }`, created at startup by `auto-index-creation`.
- `mock_provider_payments`: see the mock provider above.

No card number, CVV or expiry is stored or accepted anywhere.

CORS: `/api/v1/checkout/**` allows `GET`, `HEAD`, `POST`, `OPTIONS` with `Content-Type`, `Accept`, `Accept-Language`, `X-Cart-Id`, `X-Checkout-Token` and `Authorization`, and exposes `Location`; `/api/v1/orders/**` allows `GET`, `HEAD`, `OPTIONS` with `X-Order-Token`; `/api/v1/payments/mock/**` allows `GET`, `HEAD`, `POST`, `OPTIONS`. The webhook is called server to server and needs no CORS. All of these endpoints are public in Spring Security; the only one that reads a bearer token is `POST /api/v1/checkout/payments`, where it is optional. CSRF protection is disabled for the stateless API.

## Admin authorization

Roles: `ADMIN` and `CUSTOMER` (stored on the user). Guests are not a role: they send no token and can use only the storefront, guest-cart and guest-checkout endpoints.

Every protected operation declares its role with `@PreAuthorize`. Every controller in `controller/admin/` carries a class-level `@PreAuthorize(SecurityConstants.HAS_ROLE_ADMIN)`; a test fails the build if one does not. `controller/order/AdminOrderController` carries the same class-level annotation. In addition, `SecurityConfig` requires the `ADMIN` role for every `/api/v1/admin/**` URL as a safety net. Everything else is public.

Tokens are JWTs signed with HS256 using `JWT_SECRET`. Claims: `sub` (user id), `email`, `roles` (for example `["ADMIN"]`), `iss`, `iat` and `exp`. The signature, issuer and expiry are verified on every admin request; `exp` is required, and `exp`/`nbf` are checked with a tolerance of `JWT_CLOCK_SKEW` (60 seconds by default). A bearer token is read only on `/api/v1/admin/**`, `/api/v1/account/**` and `POST /api/v1/checkout/payments`; a stale or invalid `Authorization` header sent to any other endpoint is ignored there. Sessions, cookies, CSRF tokens, form login and HTTP Basic are not used. Responses under `/api/v1/auth/**`, `/api/v1/admin/**` and `/api/v1/account/**` carry `Cache-Control: no-cache, no-store, max-age=0, must-revalidate`; public responses keep their previous caching headers.

`POST /api/v1/auth/admin/login`

Request: `{ "email": "admin@example.com", "password": "..." }`. `email` is required, a valid email address and at most 254 characters, and is matched case-insensitively. `password` is required and at most 128 characters.

Response `200`:

```json
{ "accessToken": "eyJ...", "tokenType": "Bearer", "expiresAt": "2026-01-10T14:00:00Z" }
```

| Status | `code` | When |
|---|---|---|
| 400 | `VALIDATION_ERROR` | Missing, blank, malformed or too long `email` or `password`; missing or malformed JSON. Fields are listed in `errors`. |
| 401 | `INVALID_CREDENTIALS` | Unknown email, wrong password, inactive user, or a user who is not an `ADMIN`. The body is identical in every case, and a password check runs even for an unknown email so the response time does not reveal which emails exist. |
| 429 | `TOO_MANY_LOGIN_ATTEMPTS` | `LOGIN_MAX_FAILED_ATTEMPTS` failures for this email within `LOGIN_LOCKOUT_WINDOW`. Every attempt, even with the correct password, is rejected until the lockout ends. The response has a `Retry-After` header and a `retryAfterSeconds` property, both in seconds. A successful login resets the counter. |

Each attempt is reserved atomically before the password is checked and counts as a failure unless it succeeds, so concurrent requests for one email can never get more than `LOGIN_MAX_FAILED_ATTEMPTS` password checks within a window.

The failure counter is kept in memory per application instance and is reset by a restart. Expired entries are dropped. Admin and customer sign-in keep separate counters (keys prefixed `admin:` and `customer:`), so failed customer logins with an administrator's email never lock that administrator out of the admin login.

Password hashing: the `PasswordEncoder` is a `DelegatingPasswordEncoder` from `spring-security-crypto`. New hashes (customer registration) use PBKDF2-HMAC-SHA256 with Spring Security's 5.8 defaults (310,000 iterations, 16-byte salt) and are stored with the prefix `{pbkdf2@SpringSecurity_v5_8}`. PBKDF2 hashes the whole password, so the full 8..128 character range, including multibyte characters beyond 72 bytes, works; BCrypt would reject such passwords. Stored hashes without a prefix (`$2a$`, `$2b$`, `$2y$`, as in `seed.js` and hand-made admin documents) and hashes prefixed `{bcrypt}` are still verified with BCrypt, so existing administrators keep signing in. For an unknown email, the password is checked against a dummy hash of a random 32-byte secret, created at startup by the same encoder with the default PBKDF2 settings, so the check costs the same as for a real PBKDF2 hash. Known limitation: administrators whose stored hash is BCrypt are verified at BCrypt cost, which differs from the PBKDF2 dummy, so admin-login response times can reveal whether an email belongs to an administrator. Hashes are not upgraded on login.

`GET /api/v1/admin/me` with `Authorization: Bearer <accessToken>`

Response `200`: `{ "id": "...", "email": "admin@example.com", "role": "ADMIN" }`. Password hashes and token internals are never returned.

| Status | `code` | When |
|---|---|---|
| 401 | `AUTHENTICATION_REQUIRED` | Missing, malformed, expired or tampered token, a token signed with another key or issued by another issuer, or a token whose user no longer exists, is inactive or is not an `ADMIN` (for example a `CUSTOMER`). Carries `WWW-Authenticate: Bearer`. |
| 403 | `ACCESS_DENIED` | Safety net of the URL rule and `@PreAuthorize`. Not reached with a token issued by this backend, because a user who is not an active `ADMIN` is already rejected with `401`. |

Central revocation: on every request to `/api/v1/admin/**`, after the signature, issuer and expiry checks, `ActiveAdminAuthenticationService` loads the token's user (`sub`) from the `users` collection by `_id` and accepts the token only if that user exists, is `active` and has the role `ADMIN`. The granted authority comes from the stored role; the token's `roles` claim is not used for authorization. A deleted, deactivated or demoted admin's existing token therefore gets `401 AUTHENTICATION_REQUIRED` on the next admin request, on every admin endpoint. Nothing is cached, so the change takes effect immediately, and reactivating the user makes an unexpired token work again. Each rejection is logged at WARN with the user id only (never the email or the token). Public endpoints never read the token and never do this lookup. To sign every admin out at once, rotate `JWT_SECRET`: every token signed with the old secret is then rejected.

Swagger UI lists the `bearerAuth` scheme; use **Authorize** with the access token to call admin endpoints.

Users live in the `users` collection:

| Field | Type | Notes |
|---|---|---|
| `_id` | ObjectId | the token `sub` and the `id` returned by `/api/v1/admin/me` |
| `email` | string | stored lowercase; unique index `uk_users_email` |
| `fullName` | string | customers only; absent on hand-made admin documents |
| `phone` | string | optional, customers only |
| `passwordHash` | string | `{pbkdf2@SpringSecurity_v5_8}...` for registered customers; BCrypt (`$2a$`, `$2b$`, `$2y$` or `{bcrypt}...`) for hand-made admins; never returned |
| `role` | string | `ADMIN` or `CUSTOMER` |
| `active` | bool | `false` blocks login and every `/api/v1/admin/**` and `/api/v1/account/**` request |
| `createdAt`, `updatedAt` | date | not returned by the API |

Customers register themselves (see [Customer accounts](#customer-accounts)) and are always created with the role `CUSTOMER`. No endpoint creates administrators; they are created by hand.

### Creating the production admin

1. Generate a BCrypt hash of the admin password on a trusted machine. `htpasswd` prompts for the password twice, so it never appears in the shell history or the process list:

   ```bash
   htpasswd -nBC 12 "" | tr -d ':\n'
   ```

   This prints a `$2y$12$...` hash, which the backend accepts (unprefixed BCrypt hashes are verified with BCrypt). Keep cost 12. A login for an unknown email is checked against a PBKDF2 dummy hash generated at startup, so the response time of an admin with a BCrypt hash can differ from that of an unknown email (see the known limitation under password hashing above). Do not store the plain password anywhere.

2. Insert the document into the Atlas `users` collection by hand, with `mongosh` or Atlas Data Explorer:

   ```javascript
   db.users.insertOne({
     email: 'owner@example.com',
     passwordHash: '$2y$12$<hash from step 1>',
     role: 'ADMIN',
     active: true,
     createdAt: new Date(),
     updatedAt: new Date(),
   });
   ```

   Write the email in lowercase. The unique index `uk_users_email` is created by the backend on startup.

3. Sign in with `POST /api/v1/auth/admin/login`. To disable an admin, set `active: false`; to change the password, replace `passwordHash` with a new hash.

The `users` collection is **never** synced from local or seed data to Atlas, by any script or data-copy step. Production admins exist only because someone inserted them by hand as above. The local `admin@local.test` account and its password exist only in the local Docker database.

## Admin order management

All three endpoints need an administrator token, answer with `Cache-Control: no-store`, and report errors as `application/problem+json` with a `code`. Order management never cancels orders, never sends notifications, keeps no status history and never changes the payment status, items or totals.

### List

`GET /api/v1/admin/orders`

| Parameter | Default | Rules |
|---|---|---|
| `page` | `0` | 0..`app.admin.orders.pagination.max-page` (10000) |
| `size` | `default-page-size` (20) | 1..`max-page-size` (100) |
| `sort` | `newest` | `newest` (createdAt descending), `oldest`, `total_desc`, `total_asc`. Ties are broken by `_id` in the same direction, so pages stay stable. |
| `fulfillmentStatus` | none | One of the statuses below |
| `fulfillmentMethod` | none | `DELIVERY` or `PICKUP` |
| `orderNumber` | none | Exact match; must look like `CS-20261204-K7M2QX` |
| `createdFrom` | none | ISO-8601 instant such as `2026-12-01T00:00:00Z`; inclusive |
| `createdTo` | none | ISO-8601 instant; exclusive. `createdFrom` must be earlier than `createdTo` (error on field `createdFrom`). |

Response `200`: `{ items, page, size, totalItems, totalPages }` (same shape as `/api/v1/products`). Each item is `{ orderNumber, createdAt, contactName, fulfillmentMethod, itemCount, total, paymentStatus, fulfillmentStatus }`; `itemCount` is the sum of the item quantities. Only the customer's full name is listed; email, phone and address appear only in the details. Any invalid parameter returns `400 VALIDATION_ERROR` with the parameter in `errors[].field`.

### Details

`GET /api/v1/admin/orders/{orderNumber}` honours `Accept-Language` for item names, image alt texts, color names and pickup instructions (with the usual fallback).

Response `200`: `{ orderNumber, createdAt, updatedAt, version, contact { fullName, email, phone }, fulfillment { method, address, pickupInstructions }, items[] { variantId, productId, productSlug, productName, sku, image, size, color, quantity, unitPrice, lineTotal }, subtotal, discountTotal, deliveryFee, total, paymentStatus, fulfillmentStatus, payment { provider, providerPaymentId }, allowedNextStatuses }`. Items, prices and names are the purchase-time snapshot. The internal `_id`, `checkoutPaymentId` and `accessTokenHash` are never returned.

### Updating the fulfillment status

`PATCH /api/v1/admin/orders/{orderNumber}/fulfillment-status` with `{ "status": "PROCESSING", "version": 0 }`. `version` is the value from the details the admin is looking at. Response `200` is the updated details: the new `fulfillmentStatus`, a new `updatedAt` and `version` increased by one.

The backend first loads the order, then compares `version` (a mismatch is `ORDER_CONFLICT`), then checks that `status` is one of the allowed next statuses, and finally writes with one atomic conditional update that matches the order number, the version and the current status. If another admin changed the order in between, that update matches nothing and the response is `ORDER_CONFLICT`. Each successful change is logged at INFO with the order number, the old and new status and the admin's user id; contact data is never logged.

Statuses and allowed transitions:

| Method | Path |
|---|---|
| `DELIVERY` | `NEW` → `PROCESSING` → `SHIPPED` → `DELIVERED` |
| `PICKUP` | `NEW` → `PROCESSING` → `READY_FOR_PICKUP` → `PICKED_UP` |

`DELIVERED` and `PICKED_UP` are final. Skipping a step, going back, staying on the same status, or using a status of the other method is rejected. The transitions are configured in `application.yaml` under `app.orders.fulfillment-transitions` (method → current status → list of next statuses) and bound to `OrderFulfillmentTransitionProperties`. A status without an entry has no next status. Startup fails if the map is empty, a list is empty, a value is not a known status, or a status lists itself. Orders created before this feature stay `NEW`; no data migration is needed.

| Status | `code` | When |
|---|---|---|
| 400 | `VALIDATION_ERROR` | Malformed order number, missing or unknown `status`, missing, negative or non-integer `version`, malformed body |
| 401 | `AUTHENTICATION_REQUIRED` | No token, or a token whose user is not an active `ADMIN` |
| 404 | `ORDER_NOT_FOUND` | Unknown order number |
| 409 | `ORDER_STATUS_TRANSITION_NOT_ALLOWED` | `status` is not in the order's allowed next statuses (including the same status and any move from a final status) |
| 409 | `ORDER_CONFLICT` | `version` is not the stored version, or the order changed while the update was being written. Reload the details and try again. |

## Admin catalog management

All endpoints need an administrator token, answer with `Cache-Control: no-store`, and report errors as `application/problem+json` with a `code`. Nothing in the catalog is ever deleted: categories are only activated or deactivated, so carts and past orders that reference them keep working. Every change is logged at INFO with the entity id and the admin's user id; there is no audit history. Changes write only the edited fields with targeted MongoDB updates, never by replacing a whole document.

Localized text (`name`, `description`) is sent as an object keyed by language code, and the admin endpoints return it the same way, with every stored language:

- `name` is required and must be non-blank in every language of `app.i18n.supported-languages` (`he`, `en`, `ar`).
- `description` is optional, and so is each of its languages.
- A key that is not a supported language, a `null` text, or a text longer than its configured limit (see [Pagination limits](#pagination-limits)) returns `400 VALIDATION_ERROR` on that field.

Image URLs must be an absolute `https://` URL or a path under `/images/` (such as `/images/catalog/category-men.svg`). `http:`, `javascript:`, `data:`, protocol-relative `//host` URLs, other paths and paths containing `..` are rejected. Files are not uploaded; the admin enters a URL.

Slugs follow the storefront rule (lowercase kebab-case, at most `app.catalog.slug.max-length` characters) and cannot be changed after creation. Ids in paths must be 24-character hexadecimal MongoDB ids, otherwise `400 VALIDATION_ERROR` on the id field.

### Categories

| Endpoint | Body | Response |
|---|---|---|
| `GET /api/v1/admin/categories` | — | `200` array of categories, active and inactive, sorted by `displayOrder` and then `name` |
| `POST /api/v1/admin/categories` | `{ slug, name, description?, imageUrl?, displayOrder, active }` | `201`, `Location: /api/v1/admin/categories/{id}` |
| `PUT /api/v1/admin/categories/{categoryId}` | `{ name, description?, imageUrl?, displayOrder }` | `200`. Replaces these four fields; an omitted `description` or `imageUrl` is cleared. The slug and the active status are not changed here. |
| `PATCH /api/v1/admin/categories/{categoryId}/status` | `{ active }` | `200` |

Each category is `{ id, slug, name, description, imageUrl, displayOrder, active, productCount, activeProductCount, createdAt, updatedAt }`, where `productCount` counts all products in the category and `activeProductCount` only the active ones. `displayOrder` must be a whole number of at least `0`.

A category that still has active products cannot be deactivated (`409 CATEGORY_HAS_ACTIVE_PRODUCTS`): deactivate those products or move them to another category first. A category with only inactive products can be deactivated. Renaming a category changes the storefront at once, because products reference categories by id.

| Status | `code` | When |
|---|---|---|
| 400 | `VALIDATION_ERROR` | Malformed id, slug, name, description, image URL, display order, missing `active`, or a malformed body |
| 401 | `AUTHENTICATION_REQUIRED` | No token, or a token whose user is not an active `ADMIN` |
| 403 | `ACCESS_DENIED` | Safety net for tokens without the `ADMIN` role |
| 404 | `CATEGORY_NOT_FOUND` | Unknown category id |
| 409 | `CATEGORY_SLUG_EXISTS` | Another category already uses the slug |
| 409 | `CATEGORY_HAS_ACTIVE_PRODUCTS` | Deactivating a category that still has active products |

### Products

| Endpoint | Body | Response |
|---|---|---|
| `GET /api/v1/admin/products` | — | `200` page `{ items, page, size, totalItems, totalPages }` |
| `GET /api/v1/admin/products/{productId}` | — | `200` product details |
| `POST /api/v1/admin/products` | `{ slug, name, description?, categoryId, brand?, images, basePrice, salePrice?, featured }` | `201` product details, `Location: /api/v1/admin/products/{id}` |
| `PUT /api/v1/admin/products/{productId}` | Same fields without `slug` | `200` product details. Replaces these fields; an omitted `description`, `brand` or `salePrice` is cleared. |
| `PATCH /api/v1/admin/products/{productId}/status` | `{ active }` | `200` product details |

List parameters, all optional and combined with AND:

| Parameter | Default | Rules |
|---|---|---|
| `q` | none | Case-insensitive literal text matched against the name in every supported language and the brand; at most `app.catalog.search.max-query-length` (100) characters after trimming |
| `categoryId` | none | Only products of this category id |
| `active` | none | `true` or `false` |
| `page` | `0` | 0..`app.admin.products.pagination.max-page` (10000) |
| `size` | `default-page-size` (20) | 1..`max-page-size` (100) |

Each item is `{ id, slug, name, categoryId, categoryName, basePrice, salePrice, active, featured, variantCount, totalStock, updatedAt }`, sorted by `updatedAt` descending and then id. `name` and `categoryName` are in the language of `Accept-Language` with the usual fallback. `variantCount` and `totalStock` count every variant, active or not.

The details are `{ id, slug, name, description, categoryId, brand, images, basePrice, salePrice, active, featured, createdAt, updatedAt, variants }` with every stored language. `variants` lists all variants, active or not, sorted by `displayOrder` and then id: `{ id, sku, size, color { code, name, hexCode }, stockQuantity, active, displayOrder, updatedAt }`.

Prices in request bodies are plain JSON numbers, for example `"basePrice": 129.90, "salePrice": null`; responses keep the `{ amount, currency }` shape. `basePrice` is required, `salePrice` is optional, both must be greater than `0`, at most `99999999.99` and have at most 2 decimals, and `salePrice` must be lower than `basePrice` (error on `salePrice`). `brand`, when sent, must be non-blank and at most `max-brand-length` characters. `featured` is required.

Rules:

- A new product is always created **inactive**. Its category must exist (`404 CATEGORY_NOT_FOUND`), active or not.
- Activation (`{ "active": true }`) needs an active category and at least one active variant; otherwise `409 PRODUCT_NOT_ACTIVATABLE`. Deactivation is always allowed. Inactive products are hidden from the storefront, and the cart and checkout already reject them.
- An active product cannot be moved to an inactive category (`409 PRODUCT_NOT_ACTIVATABLE`); deactivate it first. An inactive product can be moved to any existing category.
- An active product whose variants are all inactive or out of stock stays active and visible in the storefront: out-of-stock variants are listed with `available: false`, inactive variants are not listed, and nothing can be added to the cart. The product is not deactivated automatically.
- Updates never touch the variants or their stock.

| Status | `code` | When |
|---|---|---|
| 400 | `VALIDATION_ERROR` | Malformed id, slug, category id, name, description, brand, images, prices, a missing `featured` or `active`, or a malformed body |
| 401 | `AUTHENTICATION_REQUIRED` | No token, or a token whose user is not an active `ADMIN` |
| 403 | `ACCESS_DENIED` | Safety net for tokens without the `ADMIN` role |
| 404 | `PRODUCT_NOT_FOUND` | Unknown product id |
| 404 | `CATEGORY_NOT_FOUND` | The `categoryId` in the body does not exist |
| 409 | `PRODUCT_SLUG_EXISTS` | Another product already uses the slug |
| 409 | `PRODUCT_NOT_ACTIVATABLE` | Activating without an active category or an active variant, or moving an active product to an inactive category |

### Product images

`images` is required on create and update and replaces the whole list: `[{ url, alt?, color? }]`, in display order (the first image is the primary image on product cards). Send `[]` for no images. At most `max-images-per-product` (20) images; each `url` follows the image URL rule above, `alt` is optional localized text (at most `max-image-alt-length` characters per language), and `color` is an optional lowercase kebab-case color code (the variant color the image shows). Errors are reported on fields such as `images`, `images[0].url` or `images[0].alt`. Images are returned the same way in the details, with every stored `alt` language.

### Variants

| Endpoint | Body | Response |
|---|---|---|
| `POST /api/v1/admin/products/{productId}/variants` | `{ sku, size?, color { code, name, hexCode? }, stockQuantity, displayOrder, active }` | `201` variant, `Location: /api/v1/admin/products/{productId}/variants/{variantId}` |
| `PUT /api/v1/admin/products/{productId}/variants/{variantId}` | `{ sku, size?, color, displayOrder }` | `200` variant. The stock and the active status are never changed here. |
| `PATCH /api/v1/admin/products/{productId}/variants/{variantId}/status` | `{ active }` | `200` variant |

Each variant is `{ id, sku, size, color { code, name, hexCode }, stockQuantity, active, displayOrder, updatedAt }`.

- `sku` is required, uppercase letters and digits in hyphen-separated groups (`MEN-OXF-BLU-M`), at most `max-sku-length` characters, and unique across all products (`409 SKU_EXISTS`, also when two admins race, through the unique index `uk_product_variants_sku`).
- `size` is one of `app.catalog.variants.allowed-sizes`, matched exactly (`M`, not `m`), or omitted/`null` for one-size products.
- `color.code` is required, lowercase kebab-case, at most 50 characters; `color.name` is required in every supported language; `color.hexCode` is optional and must look like `#1E3A8A`.
- A product has at most one variant per size and color code; a second one returns `409 VARIANT_ALREADY_EXISTS` (two one-size variants of the same color count as duplicates, because a missing `size` is indexed as `null`). The backend checks this before writing, and the unique index `uk_product_variants_product_size_color` on `{ productId, size, color.code }` rejects two simultaneous identical requests; a duplicate key on that index also returns `VARIANT_ALREADY_EXISTS`, while one on `uk_product_variants_sku` returns `SKU_EXISTS`.
- The index is created at startup by `spring.data.mongodb.auto-index-creation: true`, in every environment, with the database user from `MONGODB_URI` (it needs the `createIndex` permission). Index creation fails if the collection already holds two variants of one product with the same size and color code, and Spring Data then stops the startup with the index error. Before deploying to an environment with existing data, check that this aggregation returns nothing and fix any duplicates it lists: `db.product_variants.aggregate([{ $group: { _id: { productId: "$productId", size: "$size", color: "$color.code" }, count: { $sum: 1 } } }, { $match: { count: { $gt: 1 } } }])`.
- `stockQuantity` (create only) is a whole number from `0` to `max-stock-quantity`; `displayOrder` is a whole number of at least `0`.
- A variant id that belongs to another product returns `404 VARIANT_NOT_FOUND`.
- Deactivating the last active variant of an active product is allowed: the product stays active and visible but has nothing to buy. To hide it, deactivate the product.
- Variant writes update only the edited fields, so they never overwrite stock that checkout is decrementing at the same time.

| Status | `code` | When |
|---|---|---|
| 400 | `VALIDATION_ERROR` | Malformed ids, SKU, size, color, negative or non-integer stock or display order, a missing `active`, or a malformed body |
| 404 | `PRODUCT_NOT_FOUND` | Unknown product id |
| 404 | `VARIANT_NOT_FOUND` | Unknown variant id, or a variant of another product |
| 409 | `VARIANT_ALREADY_EXISTS` | The product already has a variant with this size and color |
| 409 | `SKU_EXISTS` | Another variant already uses the SKU |

### Inventory

`PUT /api/v1/admin/products/{productId}/variants/{variantId}/stock` with `{ "stockQuantity": 12, "expectedStockQuantity": 10 }`. Response `200` is the variant with the new stock.

Stock is kept per variant (product + size + color) in `product_variants.stockQuantity`, the same field the storefront `available` flag, the cart and checkout read and that checkout decrements atomically. `expectedStockQuantity` is the value the admin saw when the edit started. The backend writes with one conditional update that matches the variant id, the product id and `stockQuantity == expectedStockQuantity`, so a sale made in the meantime is never overwritten. If nothing matches because the stock changed, the response is `409 STOCK_CONFLICT` with the stored value in `currentStockQuantity`; reload and try again. A variant stored without a `stockQuantity` is treated as `0` (as in the storefront and in the `currentStockQuantity` of a conflict), so `expectedStockQuantity: 0` also matches a missing or `null` stored stock. Setting the stock to `0` is allowed and leaves the variant and the product active (shown as unavailable). Each change is logged at INFO with the old and new stock and the admin's user id.

| Status | `code` | When |
|---|---|---|
| 400 | `VALIDATION_ERROR` | Malformed ids, or a missing, negative, non-integer or above-`max-stock-quantity` `stockQuantity` or `expectedStockQuantity` (the `errors` entry names the field, e.g. `must be at most 1000000`) |
| 404 | `PRODUCT_NOT_FOUND` | Unknown product id |
| 404 | `VARIANT_NOT_FOUND` | Unknown variant id, or a variant of another product |
| 409 | `STOCK_CONFLICT` | The stored stock is no longer `expectedStockQuantity` |

## Customer accounts

Customers register, sign in, read their profile and see the orders they placed while signed in. Past guest orders are not matched by email and are never linked to an account.

`POST /api/v1/auth/customer/register`

Request: `{ "fullName": "Dana Levi", "email": "dana@example.com", "password": "...", "phone": "+972 50-123-4567" }`. `fullName` is required, 2..100 characters. `email` is required, a valid address of at most 254 characters, and is stored stripped and lowercased. `password` is required, 8..128 characters, with no composition rules; it is stored only as a PBKDF2 hash (`{pbkdf2@SpringSecurity_v5_8}`, see the password hashing notes under [Admin authorization](#admin-authorization)). `phone` is optional (omit it or send `null`) and must match `^\+?[0-9 ()-]{7,20}$` when present. These are the same name, email and phone rules as the checkout contact.

Response `201`: `{ "accessToken": "eyJ...", "tokenType": "Bearer", "expiresAt": "..." }`. The new account is active and signed in at once.

| Status | `code` | When |
|---|---|---|
| 400 | `VALIDATION_ERROR` | Any invalid field; every invalid field is listed in `errors`. |
| 409 | `EMAIL_ALREADY_REGISTERED` | An account (customer or administrator) already uses this email, compared case-insensitively. Also returned when two registrations for the same email race, through the unique index. |

`POST /api/v1/auth/customer/login`

Request `{ "email", "password" }` with the same rules as the admin login. Response `200` with the same token body. Errors: `400 VALIDATION_ERROR`; `401 INVALID_CREDENTIALS` with an identical body for an unknown email, a wrong password, an inactive account or an account that is not a `CUSTOMER` (administrators must use the admin login, and customers cannot use it); `429 TOO_MANY_LOGIN_ATTEMPTS` with `Retry-After` and `retryAfterSeconds`. Throttling, the dummy password check for unknown emails and the in-memory failure counter work exactly like the admin login and share its settings, but customer failures are counted separately from admin failures (prefix `customer:`).

Customer tokens have the same claims as admin tokens (`roles: ["CUSTOMER"]`), are signed with the same `JWT_SECRET` and live for `CUSTOMER_TOKEN_TTL` (24 hours by default).

Account endpoints, all with `Authorization: Bearer <customer access token>` and `Cache-Control: no-store`:

- `GET /api/v1/account/me` returns `{ fullName, email, phone }`; `phone` is `null` when it was not given.
- `GET /api/v1/account/orders?page=0&size=20` returns `{ items, page, size, totalItems, totalPages }`, the same page shape as the catalog. Each item is `{ orderNumber, createdAt, total: Money, itemCount, paymentStatus, fulfillmentStatus }`, where `itemCount` is the sum of the line quantities. Orders are sorted by `createdAt` descending, then `_id` descending. `page` and `size` follow `app.account.orders.pagination`; out-of-range or non-numeric values get `400 VALIDATION_ERROR`. A customer without orders gets `items: []`.
- `GET /api/v1/account/orders/{orderNumber}` returns the same body as the guest `GET /api/v1/orders/{orderNumber}`, localized with `Accept-Language`. An unknown order number, an order of another customer and a guest order all get the identical `404 ORDER_NOT_FOUND`.

| Status | `code` | When |
|---|---|---|
| 401 | `AUTHENTICATION_REQUIRED` | Missing, malformed, expired or tampered token, or a token whose account no longer exists or is inactive. Carries `WWW-Authenticate: Bearer`. |
| 403 | `ACCESS_DENIED` | A valid token of an active account that is not a `CUSTOMER` (an administrator). |

Revocation works like the admin one: on every request to `/api/v1/account/**` and on a `POST /api/v1/checkout/payments` that carries a token, `ActiveAccountAuthenticationService` loads the token's user and accepts it only while the user exists and is `active`; the granted role comes from the stored user, not from the `roles` claim. A deactivated customer's existing token therefore gets `401` immediately. Customer tokens sent to `/api/v1/admin/**` get `401 AUTHENTICATION_REQUIRED`, like any token of a user who is not an active administrator.

## Deployment (Render)

Set these environment variables on the Render service:

- `SPRING_PROFILES_ACTIVE=prod`
- `MONGODB_URI`: the Atlas connection string for a least-privilege database user. This user also needs permission to create indexes, because `spring.data.mongodb.auto-index-creation` is enabled.
- `FRONTEND_ORIGINS`: the deployed frontend origin(s)
- `STORE_CURRENCY`: optional, since `application-prod.yaml` already sets `ILS`
- `JWT_SECRET`: required, at least 32 bytes, for example the output of `openssl rand -base64 48`. It is not in `application-prod.yaml`; without it the app does not start.
- `PAYMENT_PROVIDER`: set to `mock` in `application-prod.yaml` by explicit decision (simulated payments, nothing is charged); override it here when a real provider is added.
- `PAYMENT_RETURN_BASE_URL`: required, the deployed frontend origin (for example `https://clothing-store-fe.onrender.com`); without it the app does not start.

`I18N_SUPPORTED_LANGUAGES` and `I18N_FALLBACK_LANGUAGE` are optional (defaults `he,en,ar` and `en`), as are `JWT_ISSUER`, `ADMIN_TOKEN_TTL`, `CUSTOMER_TOKEN_TTL`, the `ACCOUNT_ORDERS_*` limits, `LOGIN_MAX_FAILED_ATTEMPTS`, `LOGIN_LOCKOUT_WINDOW` and the checkout variables. `application-prod.yaml` sets `PAYMENT_PROVIDER: mock` on purpose: the deployed demo takes no real payments. Set `PAYMENT_PROVIDER` on Render to switch once a real adapter exists. Create the first administrator by hand (see [Creating the production admin](#creating-the-production-admin)). Before deploying the localized catalog, the Atlas data must be converted to the `{ en, he, ar }` format and every variant color must get a `code`; otherwise catalog and cart endpoints fail on the old documents.

`PORT` is provided by Render. The OS environment overrides the empty values in `application-prod.yaml`.
