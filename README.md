# Arc1x — Lock-Free Reference-Counted Object Pool for Java

[![Java](https://img.shields.io/badge/Java-17%2B-blue)](https://openjdk.org/)
[![Build](https://img.shields.io/badge/build-Gradle-green)](https://gradle.org/)
[![License](https://img.shields.io/badge/license-MIT-lightgrey)](#)

`arc1x` is a high-performance, **lock-free** and **garbage-free** reference-counting container for Java, inspired by Rust's `Arc<T>`. It solves a common problem in low-latency systems: how to **safely share expensive objects across multiple threads** without triggering garbage collection or paying the cost of locks.

---

## ✨ What Is It?

At its core, `arc1x` provides:

| Feature | Description |
|---|---|
| **Lock-free ref counting** | Uses `VarHandle` CAS operations instead of `synchronized` blocks |
| **Object pooling** | Reuses objects in a wait-free pool to avoid GC pressure |
| **Named pools** | Globally shared `ArcPool` instances identified by name |
| **Consumer token access control** | Optional per-consumer access enforcement using bitmask tokens |
| **AutoCloseable support** | Works seamlessly with Java's try-with-resources |

---

## 🏗️ Architecture

```
Arc<T>                        — The reference-counted wrapper
└── ArcPool<T>                — The object pool that creates/recycles Arc<T> instances
    ├── acquire()             — Checkout an Arc<T> (ref count = 1)
    ├── returnObject()        — Called automatically on last release
    └── registerConsumer()    — Issue a ConsumerToken for access control

ConsumerToken<T>              — Enforces per-consumer access to an Arc
Arc.copy()                    — Atomically increment ref count (share the Arc)
Arc.release() / close()       — Decrement ref count; returns to pool when it hits 0
```

---

## 🚀 Getting Started

### Prerequisites

- Java 17 or later (for `VarHandle` support)
- Gradle (included via the `gradlew` wrapper)

### Build the Project

```bash
# Clone the repository
git clone https://github.com/parthapalit-code/arc1x.git
cd arc1x

# Build
./gradlew build

# Run tests
./gradlew test
```

---

## 📖 How to Use It

### 1. Create an `ArcPool`

The pool manages the lifecycle of your expensive objects. You provide a factory and a maximum pool size.

```java
Arc.ArcPool<MyObject> pool = new Arc.ArcPool<>(MyObject::new, 512);
```

Or use a globally shared named pool:

```java
Arc.ArcPool<MyObject> pool = Arc.ArcPool.getOrCreateNamedPool(
    "my-pool",
    MyObject::new,
    512
);
```

### 2. Acquire and Use an Arc (try-with-resources)

The safest and most idiomatic way to use an `Arc` is with try-with-resources. The object is automatically released back to the pool when the block exits.

```java
try (Arc<MyObject> arc = pool.acquire()) {
    MyObject obj = arc.get();
    obj.doWork();
} // arc.close() is called here → ref count drops to 0 → returned to pool
```

### 3. Share an Arc Across Multiple Consumers

Call `arc.copy()` to atomically increment the reference count and hand the same `Arc` to another consumer. Each holder is responsible for calling `release()` or using try-with-resources.

```java
try (Arc<MyObject> arc = pool.acquire()) {
    // Give a copy to each consumer (ref count increases by 1 per copy)
    for (ArcConsumer consumer : consumers) {
        arc.copy();
        consumer.queue.offer(arc);
    }
} // Producer's own reference is released here

// Each consumer releases when done:
try (Arc<MyObject> arc = consumer.queue.poll()) {
    arc.get().doWork();
}
```

The object is only returned to the pool once **all** consumers have released their copy.

### 4. (Optional) Consumer Access Control

Register a consumer token to enforce that only registered consumers can access a given `Arc`.

```java
Arc.ConsumerToken<MyObject> token = pool.registerConsumer();

// Later, validate access before use:
Arc<MyObject> validated = token.checkAccess(arc); // throws AccessDeniedException if not permitted
validated.get().doWork();
```

---

## 🧵 Multi-Threaded Example

The `ArcExample` in the test sources demonstrates a full producer–consumer scenario:

- A **Producer** acquires `Arc` objects from the pool, sends copies to multiple consumer queues, and then releases its own reference.
- Multiple **Consumers** each drain their queue, use the object, and release the `Arc`.
- A **Runner** independently acquires and uses objects from the same pool.
- At the end, the pool is fully populated with reusable objects — **zero new allocations** in steady state.

```bash
# Run the multi-threaded demo
./gradlew test --tests "org.example.ArcExample"
```

Expected output shows the pool reusing objects:
```
Objects created = <small number>
Arc pool size = <up to 512>
```

---

## ⚡ Performance Design Decisions

| Decision | Rationale |
|---|---|
| `VarHandle` CAS for ref count | Avoids `AtomicInteger` object allocation; directly maps to hardware instructions |
| Intrusive node design (`Node<Arc<T>>`) | Arc instances carry their own pool node, eliminating separate allocation for bookkeeping |
| Lock-free Treiber stack for pool | Wait-free push/pop with no contention under typical load |
| Bitmask consumer tracking | O(1) consumer registration and access checks using 64-bit masks |

---

## 📁 Project Structure

```
arc1x/
├── src/
│   ├── main/java/org/arc/
│   │   └── Arc.java                    # Core implementation
│   └── test/java/org/example/
│       ├── ArcExample.java             # Multi-threaded producer/consumer demo
│       ├── ArcNamedPoolExample.java    # Named pool usage example
│       └── BitHacks.java              # Bit manipulation utilities used internally
├── build.gradle                        # Gradle build configuration
├── settings.gradle
└── gradlew / gradlew.bat              # Gradle wrapper scripts
```

---

## 🧪 Running Tests

```bash
./gradlew test
```

Tests use JUnit 5 (Jupiter) and are located under `src/test/java`.

---

## 🤝 Contributing

Contributions are welcome! Please open an issue or pull request. When contributing:

1. Fork the repository
2. Create a feature branch (`git checkout -b feature/my-feature`)
3. Commit your changes
4. Open a pull request against `main`

---

## 📄 License

This project is licensed under the MIT License.
