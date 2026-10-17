# Smart Food Delivery Management System

Java 8+ Maven project that implements a layered food-delivery platform: authentication, restaurant/menu catalog, order lifecycle, delivery policies, smart driver assignment, notifications, dynamic pricing, cash payments, and polymorphic order/driver types.

## Architecture

1. **Presentation** – `com.smartfood.presentation.SmartFoodApplication` demo entry point  
2. **Application / Service** – auth, catalog, orders, assignment, payment, pricing  
3. **Domain** – users, restaurants, orders, drivers, payments, observers  
4. **Persistence** – in-memory repositories (swap-friendly interfaces)

## Design patterns

| Pattern | Use |
| --- | --- |
| **Strategy** | Delivery/dynamic pricing (`Normal`, `PeakHour`, `ExpressDelivery`, `Promotional`), discount calculation (`Percentage`, `None`), and driver assignment (`Nearest`, `Fastest`) |
| **Observer** | Order-status notifications to customer, restaurant, and driver |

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

## CI/CD and quality

- GitHub Actions workflow: `.github/workflows/ci.yml` (JDK 11, `mvn verify`, JaCoCo artifact)
- SonarQube: `sonar-project.properties` + `sonar-maven-plugin`  
  Configure repository secrets `SONAR_TOKEN` and `SONAR_HOST_URL` to enable the Sonar job.

```bash
mvn sonar:sonar -Dsonar.host.url=http://localhost:9000 -Dsonar.token=<token>
```

## Documentation

- Javadoc: class `com.smartfood.domain.order.Order` is fully documented (type, fields, methods)
- UML class diagram: [docs/uml-class-diagram.md](docs/uml-class-diagram.md)

Generate Javadoc:

```bash
mvn javadoc:javadoc
```
