
def s(actor, verb, obj, prep=None, target=None): return (actor, verb, obj, prep, target)
def ask(verb, obj): return s("H", verb, obj, "to", "S")
def tell(obj, verb="shows"): return s("S", verb, obj, "to", "H")
def do(verb, obj, prep=None, target=None): return s("S", verb, obj, prep, target)
def sc(code, title, steps, outcome, human="User", pre="Authenticated user"):
    return dict(code=code, title=title, steps=steps, outcome=outcome, human=human, pre=pre)

UNCHANGED = "Rejected. No data changes."

def guest(req):
    return sc("G", "Not authenticated", [ask("submits", req), do("finds no authenticated identity for", req),
              tell("Authentication Required Message")], UNCHANGED, "Guest", "Not logged in (never logged in, or logged out)")

def notfound(req, what):
    return sc("NF", f"{what} ID unknown or owned by another user",
              [ask("submits", req), do(f"finds no owned {what} for", req), tell("Not Found Message")],
              UNCHANGED + " Same response for unknown and foreign IDs.")

LOC = do("locates by task ID", "Task", "within", "User's Own Lists")
STORIES = []
def story(no, slug, title, *scs): STORIES.append(dict(no=no, slug=slug, title=title, scenarios=list(scs)))

G = dict(human="Guest", pre="Guest")
story(1, "registration", "Registration",
 sc("M", "Successful registration", [ask("submits", "Registration Form (username, password)"),
    do("trims and validates", "Username"), do("checks uniqueness of", "Username", "among", "User Accounts"),
    do("validates length of", "Password"), do("hashes", "Password", "into", "Password Hash"),
    do("creates", "User Account"), tell("Registration Confirmation")], "New account stored with a hash only.", **G),
 sc("A1", "Missing username or password", [ask("submits", "Incomplete Registration Form"), do("detects missing field in", "Incomplete Registration Form"), tell("Required Field Error")], "No account created. A blank username (after trimming) counts as missing.", **G),
 sc("A2", "Username already taken", [ask("submits", "Registration Form"), do("finds trimmed name of", "Registration Form", "among", "User Accounts"), tell("Username Taken Error")], "No account created.", **G),
 sc("A3", "Password shorter than 8 characters", [ask("submits", "Registration Form"), do("rejects short password in", "Registration Form"), tell("Password Length Error")], "No account created.", **G))

TRIM = do("trims", "Username", "from", "Credentials")
LOOK = do("looks up", "User Account", "by", "Username")
story(2, "login", "Login",
 sc("M", "Successful login", [ask("submits", "Credentials"), TRIM, LOOK,
    do("verifies", "Credentials", "against", "Password Hash"), do("starts", "Authenticated Session"), tell("Welcome Message")], "The person is now an authenticated user.", **G),
 sc("A1", "Unknown username", [ask("submits", "Credentials"), TRIM, do("finds no account for", "Username"), tell("Invalid Credentials Error")], "Person remains a guest.", **G),
 sc("A2", "Wrong password", [ask("submits", "Credentials"), TRIM, LOOK, do("fails to verify", "Credentials", "against", "Password Hash"), tell("Invalid Credentials Error")], "Person remains a guest. Same message as A1.", **G))

story(3, "logout", "Logout",
 sc("M", "Successful logout", [ask("sends", "Logout Request"), do("ends", "Authenticated Session"), tell("Logout Confirmation")], "Person is a guest; US4-US12 need a new login."),
 sc("A1", "Operation attempted after logout", [ask("submits", "US4-US12 Request"), do("finds no session for", "US4-US12 Request"), tell("Authentication Required Message")], UNCHANGED, "Guest", "Logged out"))

F = "New List Form (name)"
story(4, "create-list", "Create List",
 sc("M", "List created", [ask("submits", F), do("trims and validates", "List Name"), do("checks uniqueness of", "List Name", "among", "User's Own Lists"),
    do("creates", "Todo List", "owned by", "User Account"), tell("List Created Message")], "New empty list. Other users may use the same name."),
 sc("A1", "Name empty or longer than 40 characters", [ask("submits", F), do("rejects length of name in", F), tell("List Name Error")], UNCHANGED),
 sc("A2", "User already has this trimmed name", [ask("submits", F), do("finds name of", F, "among", "User's Own Lists"), tell("Duplicate List Name Error")], UNCHANGED),
 guest(F))

R = "View Lists Request"
story(5, "view-lists", "View Lists",
 sc("M", "Lists displayed", [ask("sends", R), do("selects", "User's Own Lists"), do("counts", "Incomplete Tasks", "in each of", "User's Own Lists"),
    tell("List Overview (ID, name, remaining count)")], "Every owned list is shown, including those with count 0."),
 sc("A1", "User has no lists", [ask("sends", R), do("finds nothing in", "User's Own Lists"), tell("No Lists Message")], "Informative message."),
 guest(R))

R = "Delete List Request (list ID)"
story(6, "delete-list", "Delete List",
 sc("M", "Empty list deleted", [ask("submits", R), do("finds owned", "Todo List", "by", "List ID"), do("confirms no tasks in", "Todo List"),
    do("deletes", "Todo List"), tell("List Deleted Message")], "The list no longer exists."),
 sc("A1", "List contains a task (any status)", [ask("submits", R), do("finds owned", "Todo List", "by", "List ID"), do("finds a task in", "Todo List"), tell("List Not Empty Reason")], UNCHANGED + " One completed task is enough."),
 notfound(R, "list"), guest(R))

F = "New Task Form (list ID, title, priority, optional due date)"
def bad7(code, title, err): return sc(code, title, [ask("submits", F), do("finds owned", "Todo List", "by", "List ID"), do("rejects a value in", F), tell(err)], UNCHANGED)
story(7, "add-task", "Add Task",
 sc("M", "Task added with a valid due date", [ask("submits", F), do("finds owned", "Todo List", "by", "List ID"), do("validates", "Task Title, Priority"),
    do("validates (real date, not before today)", "Due Date"), do("creates INCOMPLETE", "Task", "with", "Due Date"), do("adds", "Task", "to", "Todo List"), tell("Task Added Message (task ID)")], "INCOMPLETE task with a due date and a globally unique task ID."),
 sc("M2", "Task added without a due date", [ask("submits", "New Task Form without due date"), do("finds owned", "Todo List", "by", "List ID"), do("validates", "Task Title, Priority"),
    do("creates INCOMPLETE", "Task", "without", "Due Date"), do("adds", "Task", "to", "Todo List"), tell("Task Added Message (task ID)")], "INCOMPLETE task with no due date and a globally unique task ID."),
 bad7("A1", "Title empty or longer than 80 characters", "Title Error"),
 bad7("A2", "Priority not LOW, MEDIUM or HIGH", "Priority Error"),
 bad7("A3", "Due date is not a valid Gregorian date", "Invalid Date Error"),
 bad7("A4", "Due date is before today", "Past Date Error"),
 notfound(F, "list"), guest(F))

R = "View Tasks Request (list ID)"
story(8, "view-tasks", "View Tasks in a List",
 sc("M", "Tasks displayed", [ask("submits", R), do("finds owned", "Todo List", "by", "List ID"), do("reads", "Tasks", "from", "Todo List"),
    tell("Task Table (ID, title, priority, due date, status)")], "A task without a due date shows 'No due date'."),
 sc("A1", "List is empty", [ask("submits", R), do("locates by list ID", "Todo List", "within", "User's Own Lists"), do("verifies there are no tasks in", "Todo List"), tell("Empty List Message")], "Informative message. No data changes."),
 notfound(R, "list"), guest(R))

F = "Task Changes (task ID, new values)"
def bad9(code, title, err): return sc(code, title, [ask("submits", F), LOC, do("identifies INCOMPLETE status of", "Task"), do("rejects one value in", F), tell(err)], UNCHANGED + " Valid values in the same request are NOT applied.")
story(9, "edit-task", "Edit Task",
 sc("M", "Task edited", [ask("submits", F), LOC, do("identifies INCOMPLETE status of", "Task"), do("validates every new value in", F),
    do("applies all", F, "to", "Task"), tell("Task Updated Message")], "All supplied changes applied together. Omitted fields are kept."),
 sc("A1", "Remove existing due date", [ask("submits", "Remove Due Date Request (task ID)"), LOC, do("identifies INCOMPLETE status of", "Task"), do("removes", "Due Date", "from", "Task"), tell("Task Updated Message")], "Task has no due date."),
 sc("A2", "Task is completed", [ask("submits", F), LOC, do("identifies COMPLETED status of", "Task"), do("rejects editing of", "Task"), tell("Completed Task Not Editable Error")], UNCHANGED),
 bad9("A3", "Invalid title", "Title Error"), bad9("A4", "Invalid priority", "Priority Error"),
 bad9("A5", "New due date invalid or before today", "Due Date Error"),
 notfound(F, "task"), guest(F))

def st(code, title, req, frm, to):
    return sc(code, title, [ask("submits", req), LOC, do(f"changes {frm} to {to} in", "Task"),
              do("derives new", "Remaining Count", "of", "Todo List"), tell("Status Changed Message")], f"Task is {to}; the count seen in US5 reflects it.")
R = "Status Request (task ID, target status)"
story(10, "change-status", "Change Task Status",
 st("M", "Mark task completed", "Complete Request (task ID)", "INCOMPLETE", "COMPLETED"),
 st("A1", "Return task to incomplete", "Reopen Request (task ID)", "COMPLETED", "INCOMPLETE"),
 sc("A2", "Requested status equals current status", [ask("submits", R), LOC, do("compares", "Requested Status", "with", "Task Status"), do("rejects equal", "Requested Status"), tell("Status Unchanged Error")], UNCHANGED),
 notfound(R, "task"), guest(R))

R = "Delete Task Request (task ID)"
ASK = [ask("submits", R), LOC, do("asks for", "Deletion Confirmation", "from", "User Account")]
ASK[2] = tell("Confirmation Question", "asks")
story(11, "delete-task", "Delete Task",
 sc("M", "Deletion confirmed (either status)", ASK + [ask("confirms", "Confirmation Answer"), do("removes", "Task", "from", "Todo List"), tell("Task Deleted Message")], "Task removed."),
 sc("A1", "User cancels", ASK + [ask("cancels", "Confirmation Answer"), tell("Deletion Cancelled Message")], "Task remains, unchanged."),
 notfound(R, "task"), guest(R))

R = "Overdue Tasks Request"
story(12, "overdue-tasks", "View Overdue Tasks",
 sc("M", "Overdue tasks displayed", [ask("sends", R), do("selects", "User's Own Lists"), do("selects INCOMPLETE, due before today", "Tasks", "from", "User's Own Lists"),
    do("sorts by due date, then task ID", "Overdue Tasks"), tell("Overdue Report (task, list name)")], "Tasks due today or without a date are excluded."),
 sc("A1", "Nothing is overdue (assumed message)", [ask("sends", R), do("finds no match in", "User's Own Lists"), tell("No Overdue Tasks Message")], "Informative message."),
 guest(R))
