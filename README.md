# To-Do List Management System

## Project Information

- **University:** Amirkabir University of Technology
- **Course:** Software Design Principles
- **Project:** Midterm Individual Project
- **Student:** Hananeh Ojaghi (حنانه اوجاقی)
- **Student ID:** 40313406
- **Programming Language:** Java

## Project Overview

This project is a command-line To-Do List Management System developed in Java. It demonstrates the software design process, from requirements analysis and domain modeling to implementation, architectural refactoring, testing, and UML documentation.

## Features

- User registration, login, and logout
- Creation, viewing, and deletion of personal to-do lists
- Creation, viewing, editing, and deletion of tasks
- Task status tracking and overdue task reporting
- User-specific data management
- Input validation and error handling
- In-memory data storage

## Project Development Stages

1. **Domain Design:** 12 user stories, domain story diagrams, main and alternative scenarios, and domain modeling.
2. **Initial Implementation:** Java domain entities, application services, command-line interface, and business rule tests.
3. **Architectural Refactoring:** Layered architecture, SOLID principles, repository abstractions, in-memory implementations, and behavioral comparison.
4. **UML Documentation:** Class, object, activity, component, deployment, and sequence diagrams.
5. **Final Report:** Documentation of requirements, design decisions, implementation, refactoring, and testing.

## Software Architecture

| Component | Responsibility |
|---|---|
| App | Application initialization and dependency configuration |
| UI | Command-line interaction and presentation |
| Service | Application logic and business rules |
| Model | Domain entities and value objects |
| Repository | Data access contracts and implementations |

## SOLID Principles

- **Single Responsibility Principle (SRP):** Separate responsibilities among classes and layers.
- **Open/Closed Principle (OCP):** Support extension through repository abstractions.
- **Liskov Substitution Principle (LSP):** Design repository implementations to satisfy their contracts.
- **Interface Segregation Principle (ISP):** Provide focused repository interfaces.
- **Dependency Inversion Principle (DIP):** Depend on repository abstractions rather than concrete storage implementations.

## Repository Structure

```text
todo-list/
├── src/
│   ├── main/
│   │   └── java/
│   │       ├── app/
│   │       ├── model/
│   │       ├── repository/
│   │       ├── service/
│   │       └── ui/
│   └── test/
│       └── java/
│           ├── AllTests.java
│           └── BehaviourCheck.java
├── docs/
│   ├── domain-design/
│   ├── behaviour-check/
│   ├── uml/
│   ├── architecture.md
│   └── final-report.pdf
├── .gitignore
└── README.md
```

## Build and Run

### Requirements

- Java Development Kit (JDK)
- Git
- A terminal or IntelliJ IDEA

### Clone the Repository

```bash
git clone https://github.com/ErikaOj/todo-list.git
cd todo-list
```

### Compile the Application

```bash
javac -encoding UTF-8 -d out -sourcepath src/main/java src/main/java/app/Main.java
```

### Run the Application

```bash
java -cp out app.Main
```

## Testing

### Compile the Tests

```bash
javac -encoding UTF-8 -d out -sourcepath src/main/java src/test/java/AllTests.java
```

### Run the Tests

```bash
java -cp out AllTests
```

The [behavioral comparison and test results](docs/behaviour-check/) document the behavior of the initial and refactored implementations.

## Documentation

- [Domain Design](docs/domain-design/README.md)
- [Domain Story Diagrams](docs/domain-design/pdf/all-diagrams.pdf)
- [Domain Model](docs/domain-design/pdf/domain-class-diagram.pdf)
- [Architecture](docs/architecture.md)
- [UML Diagrams](docs/uml/)
- [Final Project Report (PDF)](docs/final-report.pdf)

## Git Workflow

| Branch | Purpose |
|---|---|
| `main` | Final project version |
| `develop` | Integration of development stages |
| `docs/domain-design` | Domain analysis and design |
| `feature/initial-implementation` | Initial Java implementation |
| `refactor/layered-architecture` | Architectural refactoring and SOLID principles |
| `docs/uml-diagrams` | UML documentation |
| `docs/final-report` | Final report and README |

Each development stage is maintained in a separate branch and integrated into `develop` through pull requests. The completed project is merged from `develop` into `main`.

Commit messages use an English imperative format, with a maximum length of 72 characters for manually authored commit summaries:

```text
type: summary
```

## Design Limitations

- Data is stored in memory and is not retained after application termination.
- User interaction is provided through a command-line interface.
- The project is intended for educational purposes.

## Conclusion

This project demonstrates software design and development through domain modeling, layered architecture, SOLID principles, behavioral comparison, software testing, UML documentation, and version control.

## Author

**Hananeh Ojaghi — حنانه اوجاقی**

Student ID: 40313406

Amirkabir University of Technology

[GitHub Repository](https://github.com/ErikaOj/todo-list)
