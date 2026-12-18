# Smart Food Delivery Management System

Java 11+ Maven desktop application for managing food orders and delivery from Palestinian restaurants, with a special focus on Nablus. Customers can browse restaurants and menus, place and follow orders, while restaurant managers handle order status, menus, courier assignment, pricing strategies and cash-payment records. The JavaFX interface stores application data in a local SQLite database; SMTP e-mail notifications are optional.

## Architecture

1. **Presentation** – JavaFX desktop UI (`com.smartfood.presentation.fx`) and the console demo `com.smartfood.presentation.SmartFoodApplication`  
2. **Application / Service** – auth, catalog, orders, assignment, payment, pricing  
3. **Domain** – users, restaurants, orders, drivers, payments, observers  
4. **Persistence** – in-memory domain repositories backed by a transactional local SQLite snapshot for customer accounts, orders, reviews, menu availability, restaurant status and selected strategies

## Design patterns

| Pattern | Use |
| --- | --- |
| **Strategy** | Delivery/dynamic pricing (`Normal`, `PeakHour`, `ExpressDelivery`, `Promotional`), discount calculation (`Percentage`, `None`), and driver assignment (`Nearest`, `Fastest`) |
| **Observer** | Order-status notifications to customer, restaurant, and driver |

## JavaFX user interface

Run the desktop app (needs JDK 11+; JavaFX is downloaded by Maven):

```bash
./mvnw javafx:run
```

In Eclipse/IntelliJ run `com.smartfood.presentation.fx.Launcher` (after *Maven → Update Project*).

Demo accounts (password `secret`) are for local demonstration only: customer `alice` (Lina Khalil); managers `bob` (Rami Masri), `sara` (Hala Nassar), `omar` (Yazan Barghouthi), `noura`, `mahmoud` and `reem`. Do not use these credentials in a deployed system. Sample service areas cover Ramallah, Al-Bireh, Nablus, Hebron and Gaza. Prices display in shekels. Restaurant records, menus, ratings, delivery estimates, neighborhoods, drivers and demo accounts are editable in `src/main/resources/com/smartfood/presentation/fx/demo-data.properties`; translated names and descriptions live in the message bundles. Registered account passwords are stored as salted PBKDF2 hashes. Desktop data is stored locally in `%USERPROFILE%/.smartfood-delivery/smartfood.db`; an existing `orders.properties` file is migrated on first launch and left intact.

The sample directory highlights Nablus: five of the seven restaurant entries use names of real local businesses. Menu prices, delivery estimates and availability are sample values and are not a live menu feed. Seed ratings are set to zero until customers submit reviews, so the app does not present invented review scores as those businesses' ratings.

- **Customer:** browse and filter restaurants, see dish details and allergen notes, refine a delivery pin on the map, get a live price quote, place standard / express / scheduled orders, preview an approximate route, cancel, record cash-on-delivery and review delivered orders.
- **Manager:** kitchen overview with sales and popular dishes, order board (confirm → prepare → ready → out for delivery → delivered), assign couriers, cash payments, menu availability and new dishes, fleet overview, pricing and courier-assignment strategies, open/closed switch.

The desktop app uses a local SQLite database on this computer; it does not provide a remote API or synchronize multiple devices. Route display and courier ETA are estimates based on demo data, and cash payment is recorded by the app rather than processed by a payment provider. A production deployment needs a shared backend, live courier location service and payment-provider integration.

### Real e-mail (optional)

The JavaFX app sends account welcome messages and order-status notifications through SMTP when these environment variables are configured. Without SMTP settings, it prints the e-mails to the console for demonstration; it does not deliver them. Use an SMTP application password or provider credential, never your normal account password, and do not commit credentials.

PowerShell example (replace the host and account with your mail provider's SMTP settings):

```powershell
$env:SMTP_HOST = "smtp.example.com"
$env:SMTP_PORT = "587"
$env:SMTP_USER = "you@example.com"
$env:SMTP_FROM = $env:SMTP_USER
$secure = Read-Host "SMTP application password" -AsSecureString
$ptr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secure)
try { $env:SMTP_PASSWORD = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($ptr) }
finally { [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($ptr) }
.\mvnw.cmd javafx:run
Remove-Item Env:SMTP_PASSWORD, Env:SMTP_USER, Env:SMTP_FROM, Env:SMTP_HOST, Env:SMTP_PORT -ErrorAction SilentlyContinue
```

Use port 587 for required STARTTLS or port 465 for implicit TLS. Keep the SMTP password configured in the same PowerShell session used to launch the app.

## Build and test

```bash
./mvnw -B verify
```

On Windows: `mvnw.cmd -B verify`.

- JUnit 5 unit tests live under `src/test/java`
- Mockito mocks **notification**, **payment**, and **date/time** services
- JaCoCo HTML/XML reports: `target/site/jacoco/`

Run the demo:

```bash
mvn -q exec:java -Dexec.mainClass=com.smartfood.presentation.SmartFoodApplication
```

Or run `SmartFoodApplication` from Eclipse.

## Documentation

- Javadoc: class `com.smartfood.domain.order.Order` is fully documented (type, fields, methods)
- UML class diagram: [docs/uml-class-diagram.md](docs/uml-class-diagram.md)

