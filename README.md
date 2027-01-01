To-Do List Management System

Project Information

- University: Amirkabir University of Technology
- Course: Software Design Principles
- Project: Midterm Individual Project
- Student: Hananeh Ojaghi (حنانه اوجاقی)
- Student ID: 40313406
- Programming Language: Java

Project Overview

This project is a command-line To-Do List Management System developed in Java. It allows users to manage their personal to-do lists and tasks through a command-line interface.

The main objective of this project is to demonstrate the software design process, from requirements analysis and domain modeling to initial implementation, architectural refactoring, testing, and UML documentation.

Features

- User registration and authentication
- Personal to-do list management
- Task creation and management
- Task status tracking
- User-specific data management
- Command-line interaction
- Input validation and error handling
- In-memory data storage

Project Development Stages

Stage 1 — Domain Design

- Definition of 12 user stories
- Domain story diagrams
- Main and alternative scenarios
- Domain model design
- Design documentation

Stage 2 — Initial Implementation

- Implementation of domain entities
- Implementation of application services
- Development of the command-line interface
- In-memory data management
- Business rule testing

Stage 3 — Architectural Refactoring

- Migration to a layered architecture
- Application of SOLID principles
- Introduction of repository interfaces
- Implementation of in-memory repositories
- Separation of responsibilities
- Reduction of coupling between components
- Behavioral comparison between the initial and refactored implementations

Stage 4 — UML Documentation

The final system design is documented using UML diagrams, including:

- Class diagrams
- Object diagrams
- Activity diagrams
- Component diagrams
- Deployment diagrams

Stage 5 — Final Report

Preparation of the final project report, including requirements, design decisions, implementation details, architectural improvements, testing, and UML documentation.

Software Architecture

The refactored system follows a layered architecture consisting of the following components:

Component| Responsibility
App| Application initialization and dependency configuration
UI| Command-line interaction and presentation
Service| Application logic and business rules
Model| Domain entities and their relationships
Repository| Data access contracts and implementations

The architecture improves maintainability, extensibility, testability, and separation of concerns.

SOLID Principles

The refactoring process focuses on the following software design principles:

- Single Responsibility Principle (SRP): Each class has a clearly defined responsibility.
- Open/Closed Principle (OCP): Repository abstractions support extension without unnecessary modification of existing logic.
- Liskov Substitution Principle (LSP): Repository implementations follow their defined contracts.
- Interface Segregation Principle (ISP): Repository interfaces provide focused operations.
- Dependency Inversion Principle (DIP): Application services depend on repository abstractions rather than concrete storage implementations.

Repository Structure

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
│           └── AllTests.java
├── docs/
│   └── final-report.pdf
├── .gitignore
└── README.md

The "docs" directory also contains domain design documentation, diagram source files, UML diagrams, and architectural documentation.

Build and Run

Requirements

- Java Development Kit (JDK)
- Git
- A terminal or IntelliJ IDEA

Clone the Repository

git clone https://github.com/ErikaOj/todo-list.git
cd todo-list

Compile the Application

javac -encoding UTF-8 -d out -sourcepath src/main/java src/main/java/app/Main.java

Run the Application

java -cp out app.Main

Testing

The project includes automated tests for domain behavior, application services, and business rules.

Compile the Tests

javac -encoding UTF-8 -d out -sourcepath src/main/java src/test/java/AllTests.java

Run the Tests

java -cp out AllTests

Behavioral comparison is used to verify that architectural refactoring preserves the functionality of the initial implementation.

Git Workflow

The project follows a structured Git branching workflow.

Branch| Purpose
"main"| Final project version
"develop"| Integration of development stages
"docs/domain-design"| Domain analysis and design
"feature/initial-implementation"| Initial Java implementation
"refactor/layered-architecture"| Architectural refactoring and SOLID principles
"docs/uml-diagrams"| UML documentation
"docs/final-report"| Final report and README

Each development stage is maintained in a separate branch and integrated into the development branch through pull requests.

Commit messages follow a consistent English imperative format:

type: summary

Final Project Report

The complete project report is available here:

"Download Final Project Report (PDF)" (docs/final-report.pdf)

Design Limitations

- The application uses in-memory storage.
- Data is not permanently stored after application termination.
- User interaction is provided through a command-line interface.
- The project is intended for educational purposes.

Conclusion

This project demonstrates the complete software design and development process, emphasizing domain modeling, layered architecture, SOLID principles, behavioral preservation, software testing, UML documentation, and version control.

Author

Hananeh Ojaghi — حنانه اوجاقی

Student ID: 40313406

Amirkabir University of Technology

"GitHub Repository" (https://github.com/ErikaOj/todo-list)
