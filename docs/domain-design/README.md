# To-Do List - Stage 1: Domain Design

## Project structure

All paths are relative to `docs/domain-design/`.

```text
docs/domain-design/
├── README.md
├── domain-story/
│   ├── US00-legend.dot
│   ├── US01-registration.dot
│   ├── US02-login.dot
│   ├── US03-logout.dot
│   ├── US04-create-list.dot
│   ├── US05-view-lists.dot
│   ├── US06-delete-list.dot
│   ├── US07-add-task.dot
│   ├── US08-view-tasks.dot
│   ├── US09-edit-task.dot
│   ├── US10-change-status.dot
│   ├── US11-delete-task.dot
│   └── US12-overdue-tasks.dot
├── domain-model/
│   ├── domain-class-diagram.dot
│   └── domain-model-explanation.md
├── pdf/
│   ├── US00-legend.pdf
│   ├── US01-registration.pdf
│   ├── US02-login.pdf
│   ├── US03-logout.pdf
│   ├── US04-create-list.pdf
│   ├── US05-view-lists.pdf
│   ├── US06-delete-list.pdf
│   ├── US07-add-task.pdf
│   ├── US08-view-tasks.pdf
│   ├── US09-edit-task.pdf
│   ├── US10-change-status.pdf
│   ├── US11-delete-task.pdf
│   ├── US12-overdue-tasks.pdf
│   ├── domain-class-diagram.pdf
│   └── all-diagrams.pdf
└── tools/
    ├── build.py
    ├── model.py
    └── stories.py
```

## Regenerating the diagrams and PDFs

### Requirements

- Python 3
- Python packages: `reportlab` and `pypdf`
- Graphviz, with the `dot` command available on the PATH

Install the required Python packages:

```bash
pip install reportlab pypdf
```

From the `docs/domain-design/` folder, run:

```bash
python3 tools/build.py
```

On Windows, use:

```bash
python tools/build.py
```

The build script generates the domain-story diagrams in DOT format and their corresponding PDF files. It also generates the domain class diagram in DOT format and its PDF version, and combines the generated PDFs into `all-diagrams.pdf`.

To change the domain stories, edit `tools/stories.py`.

To change the domain model, edit `tools/model.py`.

The legend is defined in `tools/build.py`.

**Rendering note:** The PDFs are generated using ReportLab for the domain stories and Graphviz for the domain class diagram. The DOT files are the diagram source files and can be rendered using Graphviz.

## Generated diagrams

### Domain stories

| Story | PDF | DOT source |
| --- | --- | --- |
| US00 - Legend | [PDF](pdf/US00-legend.pdf) | [DOT](domain-story/US00-legend.dot) |
| US01 - Registration | [PDF](pdf/US01-registration.pdf) | [DOT](domain-story/US01-registration.dot) |
| US02 - Login | [PDF](pdf/US02-login.pdf) | [DOT](domain-story/US02-login.dot) |
| US03 - Logout | [PDF](pdf/US03-logout.pdf) | [DOT](domain-story/US03-logout.dot) |
| US04 - Create list | [PDF](pdf/US04-create-list.pdf) | [DOT](domain-story/US04-create-list.dot) |
| US05 - View lists | [PDF](pdf/US05-view-lists.pdf) | [DOT](domain-story/US05-view-lists.dot) |
| US06 - Delete list | [PDF](pdf/US06-delete-list.pdf) | [DOT](domain-story/US06-delete-list.dot) |
| US07 - Add task | [PDF](pdf/US07-add-task.pdf) | [DOT](domain-story/US07-add-task.dot) |
| US08 - View tasks | [PDF](pdf/US08-view-tasks.pdf) | [DOT](domain-story/US08-view-tasks.dot) |
| US09 - Edit task | [PDF](pdf/US09-edit-task.pdf) | [DOT](domain-story/US09-edit-task.dot) |
| US10 - Change status | [PDF](pdf/US10-change-status.pdf) | [DOT](domain-story/US10-change-status.dot) |
| US11 - Delete task | [PDF](pdf/US11-delete-task.pdf) | [DOT](domain-story/US11-delete-task.dot) |
| US12 - Overdue tasks | [PDF](pdf/US12-overdue-tasks.pdf) | [DOT](domain-story/US12-overdue-tasks.dot) |

### Domain model

- [Domain class diagram (PDF)](pdf/domain-class-diagram.pdf)
- [Domain class diagram (DOT)](domain-model/domain-class-diagram.dot)
- [Domain model explanation](domain-model/domain-model-explanation.md)
- [All diagrams combined (PDF)](pdf/all-diagrams.pdf)

## Scope

A personal to-do manager: accounts, private lists, tasks inside lists, and an overdue view.

**Not in scope:** sharing, renaming or moving lists/tasks, account deletion, password change, reminders.

## Actors

| Actor | Role |
| --- | --- |
| Guest | Not authenticated. Registers and logs in. |
| User | Authenticated. Logs out and manages only their own data (US3-US12). |
| To-Do Application | Software system actor. Validates, changes state, responds. |

## Main concepts

- User
- Username
- Password Hash
- Todo List
- List Name
- Task
- Task Title
- Priority (`LOW`, `MEDIUM`, `HIGH`)
- Due Date (optional)
- Task Status (`INCOMPLETE`, `COMPLETED`)

Remaining count and overdue are derived, never stored.

## Notation

See [US00 - Legend](pdf/US00-legend.pdf).

A sentence reads:

```text
actor - numbered verb -> work object - preposition -> actor or work object
```

| Symbol | Meaning |
| --- | --- |
| `M`, `M2` | Success flows |
| `A1`, `A2`, ... | Alternative flows |
| `NF` | Not Found |
| `G` | Guest tries a protected operation |

Each scenario is a separate page numbered from 1.

Technical-looking activities (validate, hash) are shown on purpose so that acceptance criteria are traceable.

## Relationships and multiplicities

| Relationship | Multiplicity | Kind |
| --- | --- | --- |
| User owns TodoList | `1 to 0..*` | Association by `ownerId` |
| TodoList contains Task | `1 to 0..*` | Composition (same aggregate) |
| Task has DueDate | `0..1` | Optional attribute |

## Important business rules

1. Username is unique after trimming; password has at least 8 characters and is stored only as a hash.
2. Failed login leaves the person a guest; after logout, US4-US12 require login.
3. Unknown and foreign IDs give the same "Not Found".
4. List name: 1-40 characters after trimming, unique per owner.
5. Only a list with no tasks (of any status) can be deleted.
6. Title: 1-80 characters after trimming; duplicates allowed.
7. A new due date must be a valid Gregorian date, today or later.
8. Only incomplete tasks can be edited; an edit is all-or-nothing.
9. Setting the current status again is rejected.
10. Task deletion needs confirmation.
11. Overdue = `INCOMPLETE` and due date before today; ordered by due date, then task ID.
12. Every rejected operation leaves data unchanged.

## Identifiers and passwords

- `UserId`, `ListId` and `TaskId` must each be greater than 0; their constructors reject other values.
- `TaskId` is globally unique across all tasks in the application, not just within one list. Generating IDs is application-level coordination.
- `PasswordHash` rejects null and blank values. `User` stores only the hash; `RawPassword` is never a field of `User` or any persistent object.
- The authentication service coordinates `PasswordHasher.hash` (registration) and `PasswordHasher.matches` (login).

## Design decisions and assumptions

Decisions are explained in [domain-model-explanation.md](domain-model/domain-model-explanation.md).

### Assumptions

1. Usernames and list names are case-sensitive (`Work` and `work` differ).
2. "Trim" means Java `strip()`; lengths are counted in Unicode code points (matters for non-BMP characters).
3. Passwords are not trimmed; spaces count. A blank username counts as missing.
4. Username has no maximum length or character restriction. Registration and login both normalize it with `Username.of`.
5. Registration does not log the person in.
6. Date input format is `YYYY-MM-DD`.
7. "Today" is the local date of the machine, supplied by the application.
8. IDs are never reused. The user selects a task by task ID alone.
9. Editing only the title or priority of an overdue task is allowed: the old due date is not a "new value". Re-entering a past date is rejected.
10. An edit with no changes is accepted and does nothing.
11. Reopening a task with a past due date is allowed; it becomes overdue.
12. An empty overdue result shows a message (the assignment does not specify this).
13. Error message wording is not fixed, except that the assignment asks for «مورد یافت نشد» (Not Found) and «بدون مهلت» (No due date). The CLI should use these Persian texts if its language is Persian.

## Coverage checklist

| Story | Scenarios | Model support |
| --- | --- | --- |
| US1 Registration | M, A1-A3 | `Username`, `RawPassword`, `PasswordHasher.hash`, `PasswordHash`, `User.register` |
| US2 Login | M, A1-A2 | `Username.of`, `User.passwordHash`, `PasswordHasher.matches` |
| US3 Logout | M, A1| Application rule (session) |
| US4 Create list | M, A1-A2, G | `ListName`, `TodoList.create` |
| US5 View lists | M, A1, G | `remainingTaskCount`, `ListSummary` |
| US6 Delete list | M, A1, NF, G | `ensureDeletable` |
| US7 Add task | M, M2, A1-A4, NF, G | `addTask`, `TaskTitle`, `Priority`, `DueDate` |
| US8 View tasks | M, A1, NF, G | `tasks()`; "No due date" is presentation |
| US9 Edit task | M, A1-A5, NF, G | `editTask`, `TaskChanges`, `DueDateChange` |
| US10 Status | M, A1-A2, NF, G | `changeTaskStatus` |
| US11 Delete task | M, A1, NF, G | `removeTask`; confirmation is UI |
| US12 Overdue | M, A1, G | `isOverdue`, `overdueTasks`, `OverdueTask` |
