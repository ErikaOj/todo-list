# Domain model explanation

## Identity and value equality
- **Entities** (equal by ID only): User (UserId), TodoList (ListId), Task (TaskId). Two tasks with equal titles are different tasks.
- **Value objects** (immutable, equal by value): the IDs, Username, PasswordHash, ListName, TaskTitle, DueDate, TaskChanges, DueDateChange. Priority and TaskStatus are enums. RawPassword is transient: never a field of an entity, never persisted, `toString()` masked.
- In Java, `char[]` does not compare by value in a record, so RawPassword should be a final class.

## Identifier and hash constraints
Java compact constructors enforce these:

| Type | Constraint |
|---|---|
| UserId, ListId, TaskId | `value > 0` |
| PasswordHash | `encoded` is not null and not blank |

`TaskId` is **globally unique across all tasks in the application**. A value object cannot check that alone, so the application generates IDs (also for users and lists).

## Password responsibilities
- `User` stores a `PasswordHash` and exposes it read-only through `passwordHash()`. It does not hash or verify.
- `User.register` receives an already-created `PasswordHash`.
- Registration (application service): `Username.of`, `RawPassword.of`, `PasswordHasher.hash`, then `User.register`.
- Login (application service): `Username.of`, find the user, `RawPassword.of`, then `PasswordHasher.matches(rawPassword, user.passwordHash())`.
- `RawPassword.of` rejects fewer than 8 characters. At login the service must report that failure as InvalidCredentialsException, not as a validation error. A blank username at login is reported the same way.

## Aggregates
- `User` is one aggregate. It does not hold its lists; lists refer to it by `ownerId`.
- `TodoList` is an aggregate containing its tasks. This keeps "delete only if empty", "task belongs to exactly one list" and the remaining count in one place. Task mutators are package-private (`~`), so changes go through the list.

## Validation rules
| Rule | Enforced by |
|---|---|
| IDs greater than 0 | UserId, ListId, TaskId constructors |
| Hash not null or blank | PasswordHash constructor |
| Username non-blank, stripped (registration and login) | Username.of |
| Password >= 8 | RawPassword.of |
| List name 1-40, stripped | ListName.of |
| Title 1-80, stripped | TaskTitle.of |
| Priority is one of three | Priority.parse |
| Real calendar date | DueDate.parse (strict ISO) |
| New due date not before today | Task.create / Task.edit, with `today` passed in |

The "not before today" rule is **not** in the DueDate constructor: a stored date must be able to become past.

## Domain behaviour
- `isOverdue(today)`: incomplete, has a due date, and it is before today.
- `remainingTaskCount()`: counts incomplete tasks on demand.
- `changeStatus(target)`: rejects the current status.
- `ensureDeletable()`: rejects a non-empty list. The actual removal is done by the application.

## Atomic editing
1. Convert every raw input to a value object; any failure stops before the entity is touched.
2. `Task.edit` checks status and the new date.
3. Only then are fields assigned.

`DueDateChange` separates "keep", "remove" and "set", which a nullable date cannot do. A later repository must not expose half-applied objects.

### TaskChanges and DueDateChange
Both are immutable. All their parts (TaskTitle, Priority, DueDate) are immutable too.

```java
public record TaskChanges(Optional<TaskTitle> title, Optional<Priority> priority,
                          DueDateChange dueDate) { /* rejects null arguments */ }

public sealed interface DueDateChange {
    record Keep() implements DueDateChange {}
    record Remove() implements DueDateChange {}
    record SetTo(DueDate date) implements DueDateChange { /* rejects null date */ }
}
```

These are the design signatures of the two types.

| Intent | title / priority | dueDate |
|---|---|---|
| Keep the old value | `Optional.empty()` | `new DueDateChange.Keep()` |
| Set a new value | `Optional.of(value)` | `new DueDateChange.SetTo(date)` |
| Remove the value | not possible (both are mandatory) | `new DueDateChange.Remove()` |

- `null` is never a valid argument, neither for the three TaskChanges arguments nor for `SetTo.date`. It is a programming error (`NullPointerException`), not a way to say "keep" or "remove".
- `Optional.empty()` is used only for title and priority. The due date never uses Optional in TaskChanges.
- `Remove` on a task without a due date is accepted and changes nothing.
- `SetTo` is checked against `today` in `Task.edit`, before any field is assigned, so the edit stays all-or-nothing.

## Application-level coordination (not in entities)
- Username uniqueness (needs all users) and list-name uniqueness (needs all lists of one owner).
- ID generation.
- Current authenticated UserId, logout, and rejecting guests.
- Ownership: load, check `isOwnedBy`, and treat foreign as absent. For task ID operations, search only the user's own lists.
- Supplying `today`.
- Deletion confirmation (US11).
- US12: collect `overdueTasks` from all own lists, map to OverdueTask, sort with `byDueDateThenId`.
- US5: map own lists to ListSummary.

## Domain errors (unchecked exceptions)
| Exception | Raised when |
|---|---|
| ValidationException | a value object or new due date is invalid |
| UsernameTakenException, DuplicateListNameException | uniqueness fails (application level) |
| InvalidCredentialsException | login fails (application level) |
| AuthenticationRequiredException | guest calls US4-US12 (application level) |
| NotFoundException | unknown or foreign ID |
| ListNotEmptyException | ensureDeletable on a non-empty list |
| TaskNotEditableException | editing a completed task |
| StatusUnchangedException | same status requested |

## Path to Layered Architecture and SOLID
- Repositories can follow the two aggregates (users, lists). Task lookups go through the owner's lists.
- `PasswordHasher` is an interface so the algorithm can be replaced (dependency inversion). Use a salted, slow hash such as PBKDF2.
- Passing `today` in keeps date rules testable.
- Records/read models (ListSummary, OverdueTask) expose accessors implicitly.

## Self-review: weaknesses
- `TodoList` has many operations. If tasks grow more behaviour, reconsider the aggregate boundary.
- Finding a task by ID alone means scanning the user's lists; fine in memory.
- Uniqueness checks are check-then-save and not safe under concurrency (single-user CLI assumed).
- `tasks()` returns live Task objects; their getters are public and mutators package-private, but code in the same package could bypass the list.
- The stories show the application validating and hashing, which is more technical than pure Domain Storytelling.
