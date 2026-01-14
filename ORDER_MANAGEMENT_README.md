# Order Management System - DDD Implementation

A comprehensive Domain-Driven Design (DDD) order management system built with Spring Boot and Vaadin Flow, featuring real-time updates and concurrent user support.

## 🏗️ Architecture

### DDD Tactical Patterns Implemented

#### 1. **Aggregates**
- **Order** (Aggregate Root) - Manages order lifecycle, items, and pricing
- **Customer** - Customer information and addresses
- **Product** - Product catalog with pricing

#### 2. **Value Objects**
- `Money` - Immutable money representation with currency
- `Address` - Shipping/billing address
- `Discount` - Percentage or fixed amount discounts
- `OrderItem` - Individual order line items

#### 3. **Domain Events**
- `OrderCreatedEvent` - Fired when a new order is created
- `OrderUpdatedEvent` - Fired when order is modified
- `OrderStateChangedEvent` - Fired on status transitions

#### 4. **Domain Services**
- `OrderPricingService` - Complex pricing calculations
- `OrderStateTransitionService` - Order state machine validation

#### 5. **Repositories**
- Spring Data JPA repositories for all aggregates
- Custom query methods for search and filtering

## 📦 Package Structure

```
com.example.application.order/
├── domain/
│   ├── Order.java                    # Order aggregate root
│   ├── Customer.java                 # Customer aggregate
│   ├── Product.java                  # Product aggregate
│   ├── OrderStatus.java              # Order state enum
│   ├── valueobject/
│   │   ├── Money.java
│   │   ├── Address.java
│   │   ├── Discount.java
│   │   └── OrderItem.java
│   ├── event/
│   │   ├── DomainEvent.java
│   │   ├── OrderCreatedEvent.java
│   │   ├── OrderUpdatedEvent.java
│   │   └── OrderStateChangedEvent.java
│   └── service/
│       ├── OrderPricingService.java
│       └── OrderStateTransitionService.java
├── application/
│   ├── OrderService.java             # Order application service
│   ├── CustomerService.java          # Customer application service
│   └── ProductService.java           # Product application service
├── infrastructure/
│   ├── OrderRepository.java
│   ├── CustomerRepository.java
│   ├── ProductRepository.java
│   ├── OrderBroadcaster.java         # Real-time update broadcaster
│   ├── OrderEventListener.java       # Domain event handler
│   └── DataInitializer.java          # Sample data loader
└── ui/
    ├── OrderCreationView.java        # Order creation form
    ├── OrderListView.java            # Order listing with search
    └── OrderDetailsView.java         # Order details and editing
```

## ✨ Key Features

### 1. **Order Lifecycle Management**
- State machine: DRAFT → PLACED → CONFIRMED → SHIPPED → DELIVERED
- Cancellation possible from DRAFT, PLACED, and CONFIRMED states
- Validation rules for each state transition

### 2. **Flexible Pricing**
- Override product prices at order creation
- Item-level discounts (percentage or fixed amount)
- Order-level discounts
- Real-time total calculation

### 3. **Customer Management**
- Create new customers on-the-fly
- Select from existing customers
- Separate billing and shipping addresses

### 4. **Real-Time Updates**
- Vaadin Push (WebSocket) for live updates
- OrderBroadcaster pattern for pub/sub messaging
- All connected users see changes immediately

### 5. **Concurrent User Support**
- Optimistic locking via JPA @Version
- Conflict detection and resolution
- Thread-safe broadcaster implementation

### 6. **Rich UI Features**
- Fast, interactive Vaadin Flow UI
- Grid-based order listing with filters
- Search by customer name or order ID
- Status-based filtering
- Responsive design

## 🚀 Running the Application

### Development Mode
```bash
./mvnw spring-boot:run
```

Or simply:
```bash
./mvnw
```

The application will be available at: **http://localhost:8080**

### Production Build
```bash
./mvnw -Pproduction package
java -jar target/order-management-ddd-1.0-SNAPSHOT.jar
```

### Docker Build
```bash
docker build -t order-management:latest .
docker run -p 8080:8080 order-management:latest
```

## 📊 Sample Data

The application automatically loads sample data on startup:
- **3 Customers**: John Doe, Jane Smith, Bob Johnson
- **6 Products**: Laptops, accessories, monitors
- **5 Sample Orders**: Various states (DRAFT, PLACED, CONFIRMED, SHIPPED, DELIVERED)

## 🎯 Order Creation Workflow

1. **Select or Create Customer**
   - Choose existing customer OR enter new customer details
   - Provide shipping address

2. **Add Products**
   - Select product from active catalog
   - Set quantity
   - Override price if needed
   - Apply item-level discount

3. **Apply Order Discount**
   - Optional order-level discount (percentage)

4. **Add Notes**
   - Internal notes for the order

5. **Save or Place**
   - Save as DRAFT for later
   - Place order to move to PLACED status

## 🔄 Order State Transitions

```
DRAFT ──────┐
            ├──> PLACED ──> CONFIRMED ──> SHIPPED ──> DELIVERED
            │         │           │
            └─────────┴───────────┴──────> CANCELLED
```

### Editable States
- Orders can be modified in DRAFT and PLACED states
- Items can be added/removed
- Prices and discounts can be changed

### Read-Only States
- SHIPPED, DELIVERED, CANCELLED are final states
- No modifications allowed

## 🛡️ Concurrency Handling

### Optimistic Locking
```java
@Version
private Long version;
```

All aggregates use JPA's optimistic locking:
- Detects concurrent modifications
- Throws `OptimisticLockException` on conflict
- User receives friendly error message

### Real-Time Broadcasting
```java
OrderBroadcaster.register(message -> {
    ui.access(() -> {
        // Update UI safely
        refreshGrid();
    });
});
```

## 🎨 UI Components

### Order List View
- Real-time grid updates
- Search by order ID or customer name
- Filter by order status
- Status badges with color coding
- Quick navigation to order details

### Order Creation View
- Dynamic customer selection/creation
- Product search and selection
- Real-time price calculation
- Discount application
- Draft saving capability

### Order Details View
- Complete order information
- Itemized list with pricing breakdown
- Status transition buttons (context-aware)
- Notes editing
- Real-time updates when other users modify

## 🔧 Technical Stack

- **Backend**: Spring Boot 3.x, Spring Data JPA
- **Frontend**: Vaadin Flow 24.x
- **Database**: H2 (development), easily switchable to PostgreSQL/MySQL
- **Build Tool**: Maven
- **Java Version**: 21

## 📝 Key DDD Concepts Demonstrated

1. **Ubiquitous Language**: Order, Customer, Product, OrderItem, Money, Discount
2. **Bounded Context**: Order Management context
3. **Aggregate Consistency**: Order maintains invariants for all items
4. **Domain Events**: Decoupled notification of domain changes
5. **Value Objects**: Immutable Money, Address, Discount
6. **Domain Services**: Stateless pricing and state transition logic
7. **Repository Pattern**: Clean separation of persistence concerns
8. **Application Services**: Orchestration and transaction boundaries

## 🔍 Testing Concurrent Users

1. Open multiple browser windows/tabs
2. Navigate to Order List in all windows
3. Create/modify orders in one window
4. Observe real-time updates in other windows
5. Try editing the same order simultaneously to see optimistic locking

## 📈 Future Enhancements

- [ ] Inventory integration
- [ ] Payment processing
- [ ] Email notifications
- [ ] Order history/audit trail
- [ ] Advanced reporting
- [ ] Customer portal
- [ ] Mobile responsive improvements
- [ ] Unit and integration tests

## 🎓 Learning Resources

This implementation showcases:
- Clean Architecture principles
- Domain-Driven Design tactical patterns
- Real-time web application development
- Concurrent user handling
- State machine implementation
- Event-driven architecture basics

## 📄 License

This is a demonstration/educational project.
