# IOSTARShop

Spring Boot 4.1.1 storefront and shop-management app using Java 21, Spring Security 7, SQL Server, Thymeleaf, MapStruct, email OTP, and Cloudinary.

## Run locally

1. Install JDK 21 and Maven.
2. Copy `.env.example` to `.env`, then replace the database, mail, Cloudinary, and admin values with your own configuration. Do not commit `.env`.
3. Create the SQL Server database named in `DB_URL`.
4. Start the app with `mvn spring-boot:run`.

The app creates `ROLE_USER` and `ROLE_ADMIN` on startup. It creates the initial administrator only when `ADMIN_USERNAME`, `ADMIN_EMAIL`, and `ADMIN_PASSWORD` are configured and no conflicting account exists.

## Role-specific areas

- `ROLE_USER` is redirected to `/home` after login and can browse the storefront at `/products`, view product details, and manage `/profile`.
- `ROLE_ADMIN` is redirected to `/admin/dashboard`. Product CRUD is under `/admin/products`, and user management is under `/admin/users`.
- Administrators can use the `Xem cửa hàng` navigation link to preview the customer storefront. Access to `/admin/**` is restricted to administrators; other authenticated users receive the branded 403 page.

## Included features

- Username or email login, role-specific storefront and administration, profile updates, and password changes.
- Email OTP verification for registration and password recovery (six digits, five-minute expiry, five failed attempts).
- Product catalog, product details, paginated admin product CRUD, user management, and product image upload/deletion on Cloudinary.
- Bootstrap 5.3 responsive storefront, administration dashboard, and authentication pages.

All mutating web forms retain Spring Security CSRF protection.
