# Clothing Store — Project Specification

> This is the project source of truth. Claude must read it before planning or implementing every feature. If a request conflicts with this document, explain the conflict before changing anything.

## 1. Project overview

Build a modern, responsive e-commerce website dedicated exclusively to selling clothing and fashion accessories for a single store. Customers browse categories and collections, search/filter products, view product details, select sizes and colors, manage a cart, and place orders. Authorized store staff use an admin dashboard to manage products, categories, variants, inventory, promotions, and orders.

This is a clothing retail application, **not** a generic marketplace or multi-vendor platform.

### User roles
- Guest customer: browse and build a cart. Guest checkout is preferred unless the product owner decides otherwise.
- Registered customer: manage account details and view their orders.
- Store administrator/staff: manage catalog, inventory, and orders through protected admin features.

## 2. Scope

### In scope
- Responsive customer-facing store and admin dashboard.
- Home page: promotional banners, featured collections, new arrivals, popular products.
- Categories/subcategories such as Men, Women, Kids, Shoes, Accessories.
- Product listing, search, filtering, sorting, and product details/gallery.
- Clothing variants: size and color.
- Inventory tracked per purchasable variant (SKU/size/color).
- Cart, checkout, delivery/pickup selection, payment integration, order confirmation.
- Customer registration/login/profile/order history.
- Admin management of products, categories, images, variants, inventory, promotions, and orders.
- Validation, error handling, logging, automated tests, and deployment configuration.

### Out of scope unless explicitly approved
- Multi-vendor marketplace, multiple independent stores/tenants, native mobile apps.
- ERP, supplier procurement, advanced warehouse management.
- Loyalty points, subscriptions, advanced marketing automation.
- Product types unrelated to clothing and fashion accessories.

Do not add out-of-scope capabilities without approval.

## 3. Technology stack

Use this stack by default. Do not replace technologies without explaining why and obtaining approval.

### Frontend — `clothing-store-fe`
- React, Vite, TypeScript.
- React Router.
- Styled Components (**do not use Tailwind CSS**).
- Redux Toolkit for client/application state.
- TanStack Query for server state and caching.
- Axios for HTTP.
- React Hook Form and Zod for forms/validation.
- Storybook for reusable UI components.
- Vitest and React Testing Library for unit/component tests.
- Playwright for end-to-end tests.

### Backend — `clothing-store-be`
- Java 25 (use configured JDK; do not silently downgrade).
- Spring Boot 4.
- Spring Web, Spring Security, Spring Data MongoDB.
- Jakarta Bean Validation.
- Lombok for boilerplate: `@RequiredArgsConstructor` for injection, `@Slf4j` for logging, `@Getter`/`@Builder` etc.
- MapStruct for all model ↔ DTO mapping and response formatting (mappers in the `mapper` package).
- Springdoc OpenAPI.
- JUnit 5, Mockito, Testcontainers.
- Micrometer; Resilience4j only when a real resilience requirement exists.
- Spotless/Checkstyle for code formatting/style.

### Database and infrastructure
- MongoDB Atlas, configured only through an environment variable.
- Docker and Docker Compose for reproducible local development where practical.
- CI should run formatting/lint checks, tests, and build validation.
- Deployment target may be Render and/or AWS; document the actual choice.

### Architecture
- Backend uses a **Traditional Layered Architecture** (packages by layer: controller, service, repository, model, dto, mapper, exception, config, constants). Not a modular monolith, not feature packages, not microservices.
- Frontend and backend are separate applications/repositories: `clothing-store-fe` and `clothing-store-be`.
- Frontend uses feature/domain-oriented organization; backend uses layer packages (see §4).
- Keep controllers, business/application services, persistence, DTOs, and domain models clearly separated.
- Do not introduce unnecessary libraries, services, or abstractions.

## 4. Repository organization

### Frontend suggested structure
```text
src/
  app/                 # bootstrap, providers, router
  shared/
    api/ components/ hooks/ theme/ utils/ types/
  features/
    home/ catalog/ categories/ product-details/
    cart/ checkout/ auth/ account/ orders/
    wishlist/ admin/
```
Each feature may own its pages, components, hooks, API functions, schemas, and types. Avoid circular dependencies and feature-specific logic in `shared`.

### Backend structure (Traditional Layered Architecture)
Base package: `com.clothingstore.clothing_store_be` (existing).

```text
com/clothingstore/clothing_store_be/
  ClothingStoreBeApplication.java
  controller/    # REST controllers (HTTP only)
  service/       # business logic
  repository/    # Spring Data repositories and @Repository custom fragments
  model/         # MongoDB documents
  dto/           # request/response records, one top-level type per file
  mapper/        # MapStruct mappers (all conversions and response formatting)
  exception/     # exceptions, error codes, global exception handler
  config/        # configuration and @ConfigurationProperties
  constants/     # fixed literals: messages, patterns
  validation/    # custom Bean Validation constraints and validators
```
Do not create feature packages (`product/`, `category/`, …). Do not create empty packages before they are needed.

### Backend code conventions (from code review; mandatory)
- Lombok `@RequiredArgsConstructor` for injection (no hand-written constructors); `@Slf4j` for logging; log a startup-success message.
- MapStruct for every mapping; no mapping code in services, controllers, DTOs or models.
- Models and DTOs hold fields only: no methods, no logic in constructors, no static factory methods (`from`/`of`), no nested types.
- Custom repository fragments are annotated `@Repository`.
- Tunable values (page limits, defaults) live in `application.yaml`, bound via `@ConfigurationProperties` — no `static final` tunables in classes. Fixed literals (messages, regex) go in a `constants` class.
- No comments in source code; use meaningful names. Use `Optional` where a value may be null.
- The full list is in the backend agent definition (`~/.claude/agents/backend.md`, "Mandatory code conventions").

## 5. Core domain concepts

### Product
Product ID, name, description, category/subcategory reference, optional brand, images, base price, optional sale price, active/publication status, variants, timestamps.

### Product variant
Variant ID, product reference, SKU (unique where assigned), size, color (stable name/value and optional color code), optional price override only if required, stock quantity, active/available status.

**Cart items and orders must reference the selected variant, not just the parent product.** Not every size/color combination must exist.

### Category
ID, name, optional description, optional parent category, optional image, display order, active status.

### Cart
Cart/customer/session association and items containing product reference, variant reference, quantity, and relevant price snapshot. Same product in different variants must be distinguishable.

### Order
Order ID/number, customer/contact snapshot, delivery/pickup snapshot, item snapshots (product, variant, quantity, unit price), subtotal, discounts, shipping fee, total, payment status, fulfillment status, timestamps.

Orders must preserve historical product names, selected size/color, and prices even if the catalog changes later.

### Customer
Customer ID, name, contact details, authentication identity/reference, optional saved addresses, timestamps.

### Promotion/coupon
Implement only when explicitly included in approved scope. Define validity, eligibility, usage limits, and calculation rules first.

## 6. Business rules

1. A customer must select a valid, available variant before adding it to the cart.
2. Inventory is tracked per variant.
3. Backend is the source of truth for prices, discounts, shipping fees, and totals. Never trust totals sent by the browser.
4. Revalidate stock and price during checkout.
5. Prevent checkout when a variant is unavailable or stock is insufficient.
6. Inventory updates must be concurrency-safe; a frontend stock check is insufficient.
7. Cart identity distinguishes product variants.
8. Order line items preserve product/variant details and prices at purchase time.
9. Verify payment through a trusted server-side provider mechanism (verified webhook or server-to-server confirmation), not only a frontend redirect.
10. Do not mark an order paid before trusted payment confirmation.
11. Never store full payment card details; use the provider's secure flow.
12. Admin operations require backend authorization, not merely hidden UI controls.
13. Validate all inputs on the backend.
14. Currency, rounding, tax, shipping, returns, and payment-provider rules must be confirmed; do not invent them.

## 7. API conventions

- REST API under a versioned prefix such as `/api/v1`.
- Resource-oriented paths, correct HTTP methods/status codes.
- Request/response DTOs; never expose persistence documents directly.
- Validate request DTOs at the API boundary.
- Consistent error response with stable error code and safe message.
- Pagination for potentially large product/order lists.
- Consistent filtering/sorting parameters.
- OpenAPI documentation.
- Never return secrets, password hashes, internal security data, or unnecessary personal data.
- Keep frontend API types synchronized with backend contracts.

Potential resource groups (not a requirement to implement all at once):
`/api/v1/products`, `/categories`, `/cart`, `/checkout`, `/orders`, `/auth`, `/customers`, `/admin/...`.

## 8. Security and configuration

- Secrets only in environment variables or an approved secrets manager.
- Never commit `.env`, Atlas credentials, JWT secrets, payment secrets, or private keys.
- Backend: no `.env`/`.env.example`. `application.yaml` holds every property key bound to an env-var placeholder (`spring.mongodb.uri: ${MONGODB_URI}`). `application-local.yaml` / `application-prod.yaml` only set the variable values (`MONGODB_URI: mongodb://localhost:27018/clothing_store`); prod leaves secrets empty for the deployment environment to supply. No `spring.profiles.active` in YAML: choose the profile at run time (`--spring.profiles.active=local`).
- Frontend: Vite `.env.*` files may hold only non-secret public values (e.g. `VITE_API_BASE_URL`).
- Use a least-privilege MongoDB Atlas database user and appropriately restrict Atlas network access.
- HTTPS in deployed environments.
- Hash passwords with a Spring Security password encoder; never store plaintext passwords.
- Enforce role/permission checks on the backend.
- Configure CORS for known frontend origins; no production wildcard.
- Never log passwords, tokens, full connection strings, payment details, or sensitive personal data.

### MongoDB Atlas configuration

Use an environment variable, never a hardcoded URI:

```bash
MONGODB_URI="mongodb+srv://<DB_USER>:<DB_PASSWORD>@<CLUSTER_HOST>/<DATABASE_NAME>?retryWrites=true&w=majority"
MONGODB_DATABASE=clothing_store
SPRING_PROFILES_ACTIVE=local
JWT_SECRET=<GENERATE_A_LONG_RANDOM_SECRET>
FRONTEND_ORIGIN=http://localhost:5173
```

These are example names; document every actual required variable in the README and bind it in the backend profile YAML files. The real Atlas URI/password must be supplied locally or through deployment secrets, not stored in this document, source code, prompts, or Git.

## 9. UI/UX expectations

- Modern, clean fashion-retail visual language.
- Responsive desktop, tablet, and mobile layouts.
- Prominent, consistent product imagery.
- Clear category navigation and product discovery.
- Clear size/color selection, including unavailable options.
- Visible feedback after adding to cart.
- Clear pricing, discount, stock, and checkout summaries.
- Accessible labels, keyboard navigation, focus states, sufficient contrast.
- Consistent design tokens, typography, spacing, and reusable components.
- Every data-driven screen handles loading, success, empty, and error states.
- Empty states guide users toward a useful next action.
- No fake buttons or controls that do nothing.

## 10. Testing and quality

For each feature:
- Add/update unit tests.
- Add backend integration tests for persistence/business behavior where appropriate.
- Add frontend component tests for important interactions and states.
- Add/update end-to-end tests for critical journeys where appropriate.
- Cover validation, authorization, empty/error states, variants, and inventory edge cases.
- Do not claim tests passed unless actually run.
- Do not delete/weaken tests to make a build pass.
- Run relevant formatter, linter, tests, and build before reporting completion.

Critical journeys:
- Browse → product details → choose variant → add to cart.
- Update/remove cart items → checkout.
- Checkout with insufficient stock.
- Successful and failed payment outcomes.
- Admin creates/updates product and variants.
- Admin updates stock and order status.
- Customer can access only their own protected account/order data.

## 11. Implementation policy

- Implement only the requested feature and necessary dependencies.
- Do not redesign unrelated modules.
- Do not introduce microservices.
- Do not add major dependencies/frameworks/databases without approval.
- Inspect existing code before proposing changes.
- Reuse established patterns when sound.
- If repository code conflicts with this spec, report it and propose the smallest safe resolution.
- If requirements are ambiguous, ask a focused question or state a labeled assumption before coding.
- Never invent payment, tax, shipping, returns, or inventory-reservation rules.
- Update documentation when architecture, APIs, environment variables, or domain behavior changes.

## 12. Definition of Done

A feature is done only when:
1. Scope and acceptance criteria are understood.
2. Architect-approved design fits the existing codebase.
3. Implementation is complete for affected layers.
4. Validation, authorization, error handling, and relevant edge cases are covered.
5. Tests are added/updated and executed.
6. Formatting, linting, and build checks pass, or failures are reported.
7. API/docs/environment examples are updated where necessary.
8. No secrets are committed.
9. Final report lists changes, tests/results, and known limitations.

## 13. Product decisions still open

Do not silently decide:
- Store name, branding, logo, final design system.
- Final category taxonomy.
- Currency and tax rules.
- Payment provider and payment lifecycle.
- Shipping provider, delivery zones, fees, and pickup rules.
- Guest checkout versus mandatory registration.
- Email/SMS provider and notification events.
- Return, exchange, and cancellation policies.
- Coupons/promotions and wishlist in the first release.
- Required languages/localization.
- Production hosting, domain, and deployment topology.
- Performance and availability targets.

When a feature depends on one of these, identify the dependency and ask before implementing an irreversible business rule.
