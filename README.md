# Smart Campus – Sensor & Room Management API

A RESTful JAX-RS API for managing campus rooms and IoT sensors, built for the University of Westminster module **5COSC022W Client-Server Architectures**.
**Student ID: w2120177 20241283**
**Student Name: D K Hesandu Nethdula Dissanayake**

---

## API Overview

This service exposes three primary resource collections under the versioned base path `/api/v1`:

| Resource | Path | Description |
|---|---|---|
| Discovery | `GET /api/v1` | API metadata and resource links |
| Rooms | `/api/v1/rooms` | Create, list, and decommission campus rooms |
| Sensors | `/api/v1/sensors` | Register, list, and filter IoT sensors |
| Readings | `/api/v1/sensors/{id}/readings` | Append and retrieve historical sensor readings |

**Technology Stack:** Java 8, JAX-RS (Jersey 2.32), Jackson JSON, Apache Tomcat 9, Maven

---

## Project Structure

```
smartcampus/
├── pom.xml
└── src/main/
    ├── java/com/smartcampus/
    │   ├── model/          # Room, Sensor, SensorReading, ErrorMessage POJOs
    │   ├── resource/       # DataStore, DiscoveryResource, RoomResource, SensorResource, SensorReadingResource
    │   ├── exception/      # Custom exceptions + ExceptionMappers (409, 422, 403, 500)
    │   └── filter/         # LoggingFilter (request + response)
    └── webapp/WEB-INF/
        └── web.xml         # Jersey servlet configuration
```

---

## Build & Run Instructions

### Prerequisites
- **Java JDK 8+** installed
- **Apache Maven 3.6+** installed
- **Apache Tomcat 9.x** installed and configured in NetBeans

### Steps

1. **Clone the repository**
   ```bash
   git clone https://github.com/YOUR_USERNAME/smartcampus.git
   cd smartcampus
   ```

2. **Build the WAR file**
   ```bash
   mvn clean package
   ```
   The WAR file will be generated at `target/smartcampus-1.0-SNAPSHOT.war`

3. **Deploy to Tomcat**

   **Option A – NetBeans:**
   - Open the project in NetBeans (File → Open Project)
   - Right-click the project → Clean and Build
   - Right-click the project → Run (ensure Apache Tomcat 9 is set as your server)

   **Option B – Manual deploy:**
   - Copy `target/smartcampus-1.0-SNAPSHOT.war` into Tomcat's `webapps/` folder
   - Start Tomcat: `./bin/startup.sh` (Mac/Linux) or `bin\startup.bat` (Windows)

4. **Verify it's running**
   ```
   http://localhost:8080/api/v1
   ```

---

## Sample curl Commands

### 1. Discovery endpoint
```bash
curl -X GET http://localhost:8080/api/v1
```

### 2. Get all rooms
```bash
curl -X GET http://localhost:8080/api/v1/rooms
```

### 3. Create a new room
```bash
curl -X POST http://localhost:8080/api/v1/rooms \
  -H "Content-Type: application/json" \
  -d '{"id":"CONF-201","name":"Conference Room","capacity":20}'
```

### 4. Register a new sensor
```bash
curl -X POST http://localhost:8080/api/v1/sensors \
  -H "Content-Type: application/json" \
  -d '{"id":"CO2-002","type":"CO2","status":"ACTIVE","currentValue":400.0,"roomId":"CONF-201"}'
```

### 5. Get sensors filtered by type
```bash
curl -X GET "http://localhost:8080/api/v1/sensors?type=CO2"
```

### 6. Post a new sensor reading
```bash
curl -X POST http://localhost:8080/api/v1/sensors/CO2-002/readings \
  -H "Content-Type: application/json" \
  -d '{"value":415.5}'
```

### 7. Get all readings for a sensor
```bash
curl -X GET http://localhost:8080/api/v1/sensors/TEMP-001/readings
```

### 8. Attempt to delete a room that still has sensors (expect 409)
```bash
curl -X DELETE http://localhost:8080/api/v1/rooms/LIB-301
```

### 9. Post a reading to a MAINTENANCE sensor (expect 403)
```bash
curl -X POST http://localhost:8080/api/v1/sensors/OCC-001/readings \
  -H "Content-Type: application/json" \
  -d '{"value":5.0}'
```

### 10. Register a sensor with a non-existent roomId (expect 422)
```bash
curl -X POST http://localhost:8080/api/v1/sensors \
  -H "Content-Type: application/json" \
  -d '{"id":"TEMP-999","type":"Temperature","status":"ACTIVE","currentValue":0.0,"roomId":"FAKE-ROOM"}'
```

---

## Conceptual Report – Written Question Answers

---



### Part 1: Service Architecture & Setup
## Question 1
By default, JAX-RS creates a new instance of every resource class for each incoming HTTP request. This is the per-request lifecycle, and it is the default behaviour specified by the JAX-RS specification.
This has a crucial implication for in-memory data management. Because each request gets its own fresh object, any instance fields (non-static variables) declared in a resource class are destroyed after the request completes. If the rooms HashMap were stored as a regular instance field, every request would start with an empty map and data would never persist between calls.
To correctly manage shared state, all data must be stored in static fields, meaning they belong to the class itself rather than any instance. In this project, the DataStore class holds public static final Map fields for rooms, sensors, and readings. Because static fields exist for the lifetime of the JVM, they survive across requests and act as the in-memory database. In a production environment with concurrent requests, these maps would need synchronisation (e.g. using ConcurrentHashMap) to prevent race conditions where two requests modify the data simultaneously and corrupt it.


---

## Question 2

HATEOAS (Hypermedia as the Engine of Application State) means that API responses include hyperlinks describing what actions a client can take next, rather than requiring clients to have hardcoded knowledge of URL structures.
For example, instead of simply returning {"id": "LIB-301", "name": "Library"}, a HATEOAS-compliant response would also include links such as {"rel": "sensors", "href": "/api/v1/rooms/LIB-301/sensors"} and {"rel": "delete", "href": "/api/v1/rooms/LIB-301"}.
This benefits client developers significantly: they do not need to read documentation to discover available operations - the API itself guides them. It also means the server can change URL structures without breaking clients, because clients follow links rather than constructing URLs manually. This loose coupling between client and server is what Roy Fielding intended when he described REST as a mature architectural style.


---

### Part 2 - Room Management
## Question 1

Returning only IDs in a list response is bandwidth-efficient - the payload is small - but forces the client to make N additional requests to fetch the details of each room (one per ID). This is known as the N+1 problem and is particularly harmful at scale: listing 1,000 rooms would require 1,001 HTTP roundtrips.

Returning full objects increases the payload size but gives clients everything they need in a single request. This trades bandwidth for latency and is generally preferable for collections of moderate size. For very large collections, a compromise is pagination (returning full objects in pages of 20-50 at a time). In this implementation, GET /api/v1/rooms returns full room objects for usability.


---

## Question 2

Yes, DELETE idempotent in this implementation. RFC 9110 defines an idempotent operation as one where repeating the same request multiple times produces the same server state as making it once. The key word is server state, not response.
In this implementation, the first DELETE /api/v1/rooms/{roomId} removes the room and returns 204 No Content. A second identical request finds no room and returns 404 Not Found. The response code changes between calls, but the state of the server is identical after both - the room is gone either way. This is still considered idempotent by the HTTP specification. Clients should therefore be prepared to handle either 204 or 404 as a successful outcome of a DELETE operation.


---

### Part 3 – Sensor Operations & Linking
## Question 1

The @Consumes(MediaType.APPLICATION_JSON) annotation tells JAX-RS that this method will only process request bodies with a Content-Type: application/json header. If a client sends data with a different 
content type - such as text/plain or application/xml - JAX-RS will immediately reject the request before it even reaches the resource method. It returns a 415 Unsupported Media Type HTTP response. 
No deserialization is attempted, and no business logic runs. This is a built-in safeguard that protects the API from malformed input and decreases the need for defensive type-checking code inside the 
method body.

---

## Question 2

Using @QueryParam for filtering (e.g., GET /api/v1/sensors?type=CO2) is the correct RESTful approach for several reasons: 
Semantics: The path /api/v1/sensors identifies the resource collection. Query parameters are modifiers that operate on that collection. A path like /api/v1/sensors/type/CO2 implies that type/CO2 is itself a resource, which is semantically incorrect.
Optionality: Query parameters are optional. The same endpoint handles both GET /sensors (return all) and GET /sensors?type=CO2 (filtered) without needing two separate methods.
Composability: Multiple filters can be combined easily, eg:  type=CO2&status;=ACTIVE.
Path segments do not compose cleanly for multi-dimensional filtering.
Caching: Caches and proxies understand that query strings are filter/search parameters, not resource identifiers, and treat them accordingly.

---


### Part 4 – Deep Nesting with Sub
## Question 1

The sub-resource locator pattern delegates a URL sub-path to a dedicated class. In this project, SensorResource contains no reading logic itself - it simply returns a new SensorReadingResource instance 
when /api/v1/sensors/{id}/readings is requested, passing the sensorId as context.

The benefits compared to defining everything in one class are significant:

Single Responsibility: Each class has one clear job. SensorResource manages sensors. SensorReadingResource manages readings. This makes each class shorter and easier to reason about.
Testability: Smaller, focused classes are much easier to unit test in isolation.
Scalability: In a large API with dozens of nested resources, a single mega-controller class would become unmaintainable. Delegation keeps the codebase modular.
Reusability: The SensorReadingResource class could be reused in other contexts without modification.

---

### Part 5 – Advanced Error Handling, Exception Mapping & Logging
## Question 1

A 404 Not Found response means the requested resource (the URL endpoint itself) does not exist. In the case of POST /api/v1/sensors with a non-existent roomId, the endpoint /api/v1/sensors absolutely 
exists and correctly received the request.
The problem is that a field inside the otherwise-valid JSON payload references a resource that does not exist. The request was received, parsed, and understood - but it cannot be processed because of a 
logical validation failure within the data. HTTP 422 Unprocessable Entity was designed precisely for this situation - the syntax of the request is correct, but the semantic content is invalid. 
It tells the client “Your JSON was valid, but the data does not make sense in the context of our system," which is far more actionable feedback than a 404 which would imply the URL was wrong.


---

## Question 2

Exposing Java stack traces to external API consumers creates several serious security risks:

Technology fingerprinting - A stack trace reveals the exact class names, package structure, framework versions (e.g., org.glassfish.jersey 2.32), and Java version. An attacker can use this to look up known CVEs (Common Vulnerabilities and Exposures) for those exact versions.
Internal architecture exposure - Class names like com.smartcampus.resource.DataStore reveal the internal package structure, data access patterns, and architectural decisions that could guide a targeted attack.
Source code hints - Line numbers and method names in traces can hint at the logic flow, helping attackers understand where to probe for injection points or logic flaws.
The correct approach - as implemented in GlobalExceptionMapper - is to log the full trace server-side while returning only a generic, non-revealing 500 Internal Server Error message to the client.


---

## Question 3

Using a JAX-RS filter for cross-cutting concerns like logging is superior to inserting Logger.info() inside every resource method for several reasons:
DRY Principle - With many resource methods, manual logging means writing the same logging code repeatedly. A single filter handles all methods automatically.
Consistency - A filter guarantees every single request, and response is logged in exactly the same format, with no risk of a developer forgetting to add logging to a new method.
Separation of Concerns - Logging is infrastructure, not business logic. Keeping it out of resource methods makes those methods cleaner and focused solely on their domain purpose.
Maintainability - If the log format needs to change, you change it in one place rather than hunting through every resource class.
Non-invasiveness - Filters operate transparently - they can be added, removed, or modified without touching any business logic code.


---
