# Layered architecture and SOLID

## Layers
`ui` -> `service` -> `repository` (interfaces) ; `model` is the domain used by all. `app.Main` creates the implementations and injects them. The CLI reaches data only through services and does not depend on the `repository` package; `DataAccessException` belongs to `model`.

## SOLID
- **SRP:** `Session` (who is logged in), `OwnedLists` (ownership), one service per area, `ListActions` / `TaskActions` for menu commands.
- **OCP:** the CLI looks commands up in a map, so the dispatcher does not grow per command (a new command still needs its menu text). Storage or hashing can be replaced by a new implementation.
- **LSP:** any repository or `PasswordHasher` that honours the documented contract can be substituted.
- **ISP:** separate, small user and list repository interfaces.
- **DIP:** services receive repository interfaces and `PasswordHasher` through constructors.

## Repository contracts
| Method | Normal result | Nothing found | Storage failure |
|---|---|---|---|
| UserRepository.nextId | new ID | - | DataAccessException |
| UserRepository.findByUsername | Optional with user | empty Optional | DataAccessException |
| UserRepository.save | adds or replaces | - | DataAccessException |
| TodoListRepository.nextListId / nextTaskId | new ID | - | DataAccessException |
| TodoListRepository.findByOwner | lists in creation order | empty list | DataAccessException |
| TodoListRepository.save | adds or replaces | - | DataAccessException |
| TodoListRepository.delete | removes | no effect | DataAccessException |

`findByOwner` returns independent copies and `save` stores a copy. Changes reach storage only through `save`, so a save that throws leaves the stored data as it was. `User` is immutable and needs no copy. The in-memory classes themselves do not fail; failures are tested with a wrapper that throws.

## Responsibilities per user story
| US | CLI | Service | Repository |
|---|---|---|---|
| 1 Register | read credentials | AuthService.register: validate, hash | findByUsername, nextId, save |
| 2 Login | read credentials | AuthService.login: verify, start session | findByUsername |
| 3 Logout | command L | AuthService.logout | - |
| 4 Create list | read name | TodoListService.createList: unique name | findByOwner, nextListId, save |
| 5 View lists | print | TodoListService.viewLists | findByOwner |
| 6 Delete list | read ID | TodoListService.deleteList: ownership, empty | findByOwner, delete |
| 7 Add task | read fields | TaskService.addTask: validate | findByOwner, nextTaskId, save |
| 8 View tasks | print | TaskService.viewTasks | findByOwner |
| 9 Edit task | read changes | TaskService.editTask: atomic | findByOwner, save |
| 10 Status | read status | TaskService.changeStatus | findByOwner, save |
| 11 Delete task | confirm | TaskService.deleteTask | findByOwner, save |
| 12 Overdue | print | TaskService.overdueTasks: filter, sort | findByOwner |

## Behaviour before and after
`BehaviourCheck` runs the same CLI session per story, with a movable clock, on both versions. The table is based on `behaviour-check/output-before.txt` / `output-after.txt` and the test runs in `test-results-before.txt` (16 passed) and `test-results-after.txt` (19 passed). The extra tests after refactoring cover repository failures, which the first version does not have.

| Story | Success path | Failure paths | CLI output | Tests |
|---|---|---|---|---|
| US1 | account created, name trimmed | blank name, short or empty password, taken name | identical | before pass, after pass |
| US2 | login with trimmed name | wrong password, unknown user | identical | before pass, after pass |
| US3 | logout, later login | user command refused after logout | identical | before pass, after pass |
| US4 | list created | blank, 41 characters, duplicate | identical | before pass, after pass |
| US5 | ID, name, unfinished count | no lists message | identical | before pass, after pass |
| US6 | empty list deleted | list with tasks, unknown ID | identical | before pass, after pass |
| US7 | with and without due date | unknown/non-numeric list, title, priority, invalid date, past date | identical | before pass, after pass |
| US8 | all fields, no due date text | empty list, unknown ID | identical | before pass, after pass |
| US9 | edit fields, remove date | unknown ID, one invalid value, completed task | identical | before pass, after pass |
| US10 | complete and reopen, counts updated | same status, unknown ID, bad choice | identical | before pass, after pass |
| US11 | delete unfinished and completed | cancel, unknown ID | identical | before pass, after pass |
| US12 | sorted by date then ID (MovableClock) | nothing overdue; completed, undated, due-today excluded | identical | before pass, after pass |

The ownership section of the session (a second user using the first user's IDs) is also identical.
