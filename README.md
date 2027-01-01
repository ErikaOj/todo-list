# To-Do List - Daily Task Management

Individual midterm project, Software Design Principles.

## Structure
`src/main/java`: `app`, `ui`, `service`, `repository`, `model`. `src/test/java`: tests.

## Requirements
JDK 17 or newer. No external libraries. Data is kept in memory and lost on exit.

## Compile and run
```
javac -d out -sourcepath src/main/java src/main/java/app/Main.java
java -cp out app.Main
```

## Tests
```
javac -d out -sourcepath src/main/java src/test/java/AllTests.java
java -cp out AllTests
```

## Behaviour check
After compiling the tests (above):
```
javac -d out -sourcepath src/main/java src/test/java/BehaviourCheck.java src/test/java/AllTests.java
java -cp out BehaviourCheck output.txt
```

## Persian text on Windows
Output is UTF-8. If the Persian messages look wrong, run `chcp 65001` in the terminal first.

## CLI
Guest menu: register, log in, exit. User menu: 1-3 lists, 4-9 tasks, `L` logout, `0` exit. Items are chosen by ID. Priority: LOW/MEDIUM/HIGH. Dates: YYYY-MM-DD. While editing, Enter keeps a value and `-` removes the due date. Deleting a task needs `y`.

## Documentation
- Domain design: `docs/domain-design/README.md`
- Architecture: `docs/architecture.md`
- UML diagrams: `docs/uml/` (regenerate with `python3 docs/uml/build_uml.py`; needs JDK 17+, Graphviz, reportlab and pypdf)
