# Core UML Supplement

This diagram supplements `uml-class-diagram.md` with the remaining top-level non-GUI types and the nested request-item type. Existing core types are repeated only to show their relationships. JavaFX screen details and other nested types are outside this supplement's scope.

```mermaid
classDiagram
    direction TB
    class OrderRequest
    class RequestedItem
    class OrderStatusMachine
    class SystemClockService
    class GeoUtils
    class DriverStatus {
        <<enumeration>>
    }
    class DriverType {
        <<enumeration>>
    }
    class PaymentMethod {
        <<enumeration>>
    }
    class PaymentStatus {
        <<enumeration>>
    }
    class Role {
        <<enumeration>>
    }
    class SmartFoodException
    class AuthenticationException
    class DeliveryPolicyException
    class DriverAssignmentException
    class InvalidOrderException
    class InvalidStateTransitionException
    class PaymentException
    class ClockService {
        <<interface>>
    }
    OrderRequest *-- RequestedItem : items
    OrderRequest --> Address
    OrderRequest --> OrderType
    OrderService ..> OrderRequest
    Order ..> OrderStatusMachine
    OrderStatusMachine ..> OrderStatus
    ClockService <|.. SystemClockService
    GeoUtils ..> Address
    DeliveryZone ..> GeoUtils
    DeliveryAssignmentService ..> GeoUtils
    Driver --> DriverStatus
    Driver ..> DriverType
    Payment --> PaymentMethod
    Payment --> PaymentStatus
    User --> Role
    SmartFoodException <|-- AuthenticationException
    SmartFoodException <|-- DeliveryPolicyException
    SmartFoodException <|-- DriverAssignmentException
    SmartFoodException <|-- InvalidOrderException
    SmartFoodException <|-- InvalidStateTransitionException
    SmartFoodException <|-- PaymentException
    AuthService ..> AuthenticationException
    OrderService ..> DeliveryPolicyException
    OrderService ..> InvalidOrderException
    Order ..> InvalidStateTransitionException
    DeliveryAssignmentService ..> DriverAssignmentException
    PaymentService ..> PaymentException
```
