# Apache Ignite Testing Lab

A Java test automation project for exploring distributed database testing with Apache Ignite.

The project covers database operations, transactions, concurrency, transaction isolation, node failure and recovery.

## Tech Stack

- Java 25
- Apache Ignite 3.1.0
- JUnit 5
- Maven
- Docker Compose
- Awaitility
- SLF4J and Logback

## Cluster Setup

The test environment consists of three Apache Ignite nodes running in Docker containers.

```
            Java Test Framework
                     |
                Ignite Client
                     |
        +------------+------------+
        |            |            |
      node1        node2        node3
      :10800       :10801       :10802
```

| Parameter | Value |
|---|---|
| Nodes | 3 |
| Distribution zone | banking_zone |
| Partitions | 10 |
| Replicas | 3 |
| Table | accounts |

## Test Coverage

The project includes 12 automated tests.

| Test area | Tests | What is tested |
|---|---:|---|
| Connectivity | 1 | Connection and cluster topology |
| CRUD | 4 | Creating, reading, updating and deleting records |
| Transactions | 3 | Commit, rollback and rollback after partial failure |
| Concurrency | 1 | Concurrent money transfers and balance consistency |
| Isolation | 1 | Dirty read prevention |
| Node failure | 1 | Reading and writing data while one node is down |
| Node recovery | 1 | Data consistency after restarting a node |
| **Total** | **12** | |

## Project Structure

```
apache-ignite-testing/
├── src/test/
│   ├── java/
│   │   ├── client/
│   │   │   └── IgniteClientFactory.java
│   │   ├── config/
│   │   │   └── TestConfig.java
│   │   ├── repository/
│   │   │   └── AccountRepository.java
│   │   ├── tests/
│   │   │   ├── BaseTest.java
│   │   │   ├── ConnectionTest.java
│   │   │   ├── AccountsCrudTest.java
│   │   │   ├── AccountsTransactionTest.java
│   │   │   ├── AccountsConcurrencyTest.java
│   │   │   ├── AccountsIsolationTest.java
│   │   │   ├── NodeFailureTest.java
│   │   │   └── NodeRecoveryTest.java
│   │   └── utils/
│   │       ├── BalanceAssertions.java
│   │       ├── ClusterUtils.java
│   │       └── DockerComposeUtils.java
│   └── resources/
│       ├── test.properties
│       ├── logback-test.xml
│       └── junit-platform.properties
├── docker-compose.yml
├── schema.sql
├── pom.xml
├── .gitignore
└── README.md
```

## Getting Started

### Prerequisites

Make sure Java 25, Maven, Docker and Docker Compose are installed.

### 1. Start the cluster

Run the following commands from the project root:

```bash
docker compose up -d
docker compose ps
```

### 2. Initialize the cluster

Open the Ignite CLI:

```bash
docker run --rm -it --network ignite3_default apacheignite/ignite:3.1.0 cli
```

Connect to the cluster and initialize it:

```
connect http://node1:10300
cluster init --name=ignite3
cluster topology logical
```

Initialization is only needed when setting up a new cluster.

### 3. Create the database schema

Enter SQL mode:

```
sql
```

Run the SQL statements from `schema.sql`:

```sql
CREATE ZONE IF NOT EXISTS banking_zone
    (PARTITIONS 10, REPLICAS 3)
    STORAGE PROFILES['default'];

CREATE TABLE IF NOT EXISTS accounts (
    id INT PRIMARY KEY,
    balance DECIMAL(15, 2)
) ZONE banking_zone;
```

### 4. Run the tests

Exit the Ignite CLI and run the tests from the project root:

```bash
mvn clean test
```

To run a specific test class:

```bash
mvn test -Dtest=AccountsTransactionTest
mvn test -Dtest=AccountsConcurrencyTest
mvn test -Dtest=NodeFailureTest
mvn test -Dtest=NodeRecoveryTest
```

### 5. Stop the cluster

```bash
docker compose stop
```

## Framework Design

- SQL queries are kept in `AccountRepository` to avoid duplication across tests.
- Common setup, cleanup and helper methods are shared where possible.
- Awaitility is used to wait for cluster topology changes.
- Concurrent transactions are executed using `ExecutorService` and `CountDownLatch`.
- Transactions are retried on lock acquisition conflicts, with a limited number of attempts.
- Account balances are compared using `BigDecimal.compareTo()` to avoid issues with decimal scale.
- Each test prepares and cleans up its own test data.
- Tests run sequentially because some scenarios stop and restart cluster nodes.

## Configuration

Connection addresses, node names, timeouts and retry settings are stored in `src/test/resources/test.properties`.

These values can also be overridden from the command line:

```bash
mvn clean test -Dawait.timeout.seconds=120
```

To run the failure test against a different node, make sure the cluster can continue running without it:

```bash
mvn test -Dtest=NodeFailureTest -Dcluster.failure.node=node2
```

## Notes

- Node failures are simulated by stopping Docker containers.
- Recovery tests check that data is still correct and accessible after a node restarts.
- Concurrent tests do not guarantee a specific order of transaction operations.
- The cluster and database schema need to be initialized before running the tests.

This project is intended for local testing and learning.