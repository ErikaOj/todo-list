import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.*;
import model.*;
import repository.*;
import model.DomainException.*;
import service.*;
import ui.*;

public class AllTests {
    static final class MovableClock extends Clock {
        LocalDate day = LocalDate.of(2027, 1, 10);
        public ZoneId getZone() { return ZoneOffset.UTC; }
        public Clock withZone(ZoneId zone) { return this; }
        public Instant instant() { return day.atStartOfDay(ZoneOffset.UTC).toInstant(); }
    }

    static final class App {
        final MovableClock clock = new MovableClock();
        final TodoListRepository todoLists = new InMemoryTodoListRepository();
        final Session session = new Session();
        final OwnedLists owned = new OwnedLists(todoLists, session);
        final AuthService auth = new AuthService(new InMemoryUserRepository(), new Pbkdf2PasswordHasher(1000), session);
        final TodoListService lists = new TodoListService(todoLists, owned);
        final TaskService tasks = new TaskService(todoLists, owned, clock);

        void user(String name) {
            if (auth.isLoggedIn()) auth.logout();
            auth.register(name, pw());
            auth.login(name, pw());
        }

        String cli(String... input) {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            ConsoleIO io = new ConsoleIO(new BufferedReader(new StringReader(String.join("\n", input) + "\n")),
                    new PrintStream(bytes, true, StandardCharsets.UTF_8), null);
            new CommandLineInterface(io, auth, lists, tasks).run();
            return bytes.toString(StandardCharsets.UTF_8);
        }
    }

    static final class FlakyLists implements TodoListRepository {
        final TodoListRepository real = new InMemoryTodoListRepository();
        boolean readFails, writeFails;
        private void fail(boolean now) { if (now) throw new DataAccessException("down", null); }
        public ListId nextListId() { return real.nextListId(); }
        public TaskId nextTaskId() { return real.nextTaskId(); }
        public List<TodoList> findByOwner(UserId owner) { fail(readFails); return real.findByOwner(owner); }
        public void save(TodoList list) { fail(writeFails); real.save(list); }
        public void delete(ListId id) { fail(writeFails); real.delete(id); }
    }

    static void failsToAccess(Runnable action) {
        try {
            action.run();
        } catch (DataAccessException e) {
            return;
        }
        throw new AssertionError("expected DataAccessException");
    }

    static char[] pw() { return "password1".toCharArray(); }

    static void check(boolean condition) { if (!condition) throw new AssertionError("check failed"); }

    static void rejects(Class<? extends DomainException> type, Runnable action) {
        try {
            action.run();
        } catch (DomainException e) {
            if (type.isInstance(e)) return;
            throw new AssertionError("wrong exception: " + e);
        }
        throw new AssertionError("expected " + type.getSimpleName());
    }

    static int passed, failed;

    static void test(String name, Runnable body) {
        try {
            body.run();
            passed++;
            System.out.println("PASS " + name);
        } catch (Throwable e) {
            failed++;
            System.out.println("FAIL " + name + ": " + e);
        }
    }

    public static void main(String[] args) {
        test("US1 registration validation and duplicates", () -> {
            App a = new App();
            rejects(ValidationException.class, () -> a.auth.register("   ", pw()));
            rejects(ValidationException.class, () -> a.auth.register("ali", "1234567".toCharArray()));
            rejects(ValidationException.class, () -> a.auth.register("ali", new char[0]));
            a.auth.register("  ali ", pw());
            rejects(UsernameTakenException.class, () -> a.auth.register("ali", pw()));
        });
        test("US1 salted hashes, no plaintext", () -> {
            Pbkdf2PasswordHasher h = new Pbkdf2PasswordHasher(1000);
            RawPassword raw = RawPassword.of(pw());
            PasswordHash one = h.hash(raw), two = h.hash(raw);
            check(!one.equals(two) && !one.encoded().contains("password1"));
            check(h.matches(raw, one) && !h.matches(RawPassword.of("password2".toCharArray()), one));
        });
        test("US2 login success and failure", () -> {
            App a = new App();
            a.auth.register("ali", pw());
            rejects(InvalidCredentialsException.class, () -> a.auth.login("ali", "wrongpass".toCharArray()));
            rejects(InvalidCredentialsException.class, () -> a.auth.login("ali", "short".toCharArray()));
            rejects(InvalidCredentialsException.class, () -> a.auth.login("sara", pw()));
            rejects(InvalidCredentialsException.class, () -> a.auth.login(" ", pw()));
            check(!a.auth.isLoggedIn());
            a.auth.login(" ali ", pw());
            check(a.auth.isLoggedIn());
        });
        test("US3 every US4-US12 operation needs authentication after logout", () -> {
            App a = new App();
            a.user("ali");
            long list = a.lists.createList("Work");
            long task = a.tasks.addTask(list, "t", "LOW", "");
            a.auth.logout();
            List<Runnable> operations = List.of(() -> a.lists.createList("x"), () -> a.lists.viewLists(),
                    () -> a.lists.deleteList(list), () -> a.tasks.addTask(list, "t", "LOW", ""),
                    () -> a.tasks.viewTasks(list),
                    () -> a.tasks.editTask(task, Optional.of("n"), Optional.empty(), DueDateInput.keep()),
                    () -> a.tasks.changeStatus(task, TaskStatus.COMPLETED), () -> a.tasks.deleteTask(task),
                    () -> a.tasks.overdueTasks());
            operations.forEach(op -> rejects(AuthenticationRequiredException.class, op));
        });
        test("US4/US5 list names and counts", () -> {
            App a = new App();
            a.user("ali");
            check(a.lists.viewLists().isEmpty());
            rejects(ValidationException.class, () -> a.lists.createList("  "));
            rejects(ValidationException.class, () -> a.lists.createList("x".repeat(41)));
            long list = a.lists.createList(" " + "x".repeat(40) + " ");
            rejects(DuplicateListNameException.class, () -> a.lists.createList("x".repeat(40)));
            check(a.lists.viewLists().get(0).remainingCount() == 0);
            long task = a.tasks.addTask(list, "t", "LOW", "");
            check(a.lists.viewLists().get(0).remainingCount() == 1);
            a.tasks.changeStatus(task, TaskStatus.COMPLETED);
            check(a.lists.viewLists().get(0).remainingCount() == 0);
            a.user("sara");
            a.lists.createList("x".repeat(40));
        });
        test("ownership and unknown IDs", () -> {
            App a = new App();
            a.user("ali");
            long list = a.lists.createList("Work");
            long task = a.tasks.addTask(list, "secret", "LOW", "");
            a.user("sara");
            for (long id : new long[] {list, 999, 0, -1}) {
                rejects(NotFoundException.class, () -> a.lists.deleteList(id));
                rejects(NotFoundException.class, () -> a.tasks.viewTasks(id));
                rejects(NotFoundException.class, () -> a.tasks.addTask(id, "t", "LOW", ""));
            }
            rejects(NotFoundException.class, () -> a.tasks.deleteTask(task));
            rejects(NotFoundException.class, () -> a.tasks.changeStatus(task, TaskStatus.COMPLETED));
            rejects(NotFoundException.class, () -> a.tasks.requireEditableTask(task));
            check(a.lists.viewLists().isEmpty() && a.tasks.overdueTasks().isEmpty());
        });
        test("US6 only an empty list can be deleted", () -> {
            App a = new App();
            a.user("ali");
            long list = a.lists.createList("Work");
            long task = a.tasks.addTask(list, "t", "LOW", "");
            a.tasks.changeStatus(task, TaskStatus.COMPLETED);
            rejects(ListNotEmptyException.class, () -> a.lists.deleteList(list));
            a.tasks.deleteTask(task);
            a.lists.deleteList(list);
            check(a.lists.viewLists().isEmpty());
        });
        test("US7 task validation and unique IDs", () -> {
            App a = new App();
            a.user("ali");
            long list = a.lists.createList("Work"), other = a.lists.createList("Home");
            for (String[] bad : new String[][] {{" ", "LOW", ""}, {"x".repeat(81), "LOW", ""}, {"t", "URGENT", ""},
                    {"t", "LOW", "2027-02-30"}, {"t", "LOW", "2027-2-3"}, {"t", "LOW", "2027-01-09"}}) {
                rejects(ValidationException.class, () -> a.tasks.addTask(list, bad[0], bad[1], bad[2]));
            }
            check(a.tasks.viewTasks(list).isEmpty());
            long first = a.tasks.addTask(list, "x".repeat(80), "high", "2027-01-10");
            long second = a.tasks.addTask(other, "same", "LOW", "2028-02-29");
            long third = a.tasks.addTask(other, "same", "LOW", "");
            check(first == 1 && second == 2 && third == 3);
            check(a.tasks.requireOwnedTask(third).isIncomplete() && a.tasks.requireOwnedTask(third).dueDate().isEmpty());
        });
        test("US9 atomic editing", () -> {
            App a = new App();
            a.user("ali");
            long id = a.tasks.addTask(a.lists.createList("Work"), "old", "LOW", "2027-01-20");
            rejects(ValidationException.class, () -> a.tasks.editTask(id, Optional.of("new"), Optional.of("NOPE"), DueDateInput.remove()));
            rejects(ValidationException.class, () -> a.tasks.editTask(id, Optional.of("new"), Optional.of("HIGH"), DueDateInput.set("2027-01-01")));
            rejects(ValidationException.class, () -> a.tasks.editTask(id, Optional.of("  "), Optional.of("HIGH"), DueDateInput.keep()));
            java.util.function.Supplier<Task> task = () -> a.tasks.requireOwnedTask(id);
            check(task.get().title().value().equals("old") && task.get().priority() == Priority.LOW
                    && task.get().dueDate().orElseThrow().value().toString().equals("2027-01-20"));
            a.clock.day = LocalDate.of(2027, 2, 1);
            a.tasks.editTask(id, Optional.of("new"), Optional.empty(), DueDateInput.keep());
            check(task.get().title().value().equals("new") && task.get().dueDate().isPresent());
            a.tasks.editTask(id, Optional.empty(), Optional.of("HIGH"), DueDateInput.remove());
            check(task.get().priority() == Priority.HIGH && task.get().dueDate().isEmpty());
            a.tasks.changeStatus(id, TaskStatus.COMPLETED);
            rejects(TaskNotEditableException.class, () -> a.tasks.editTask(id, Optional.of("z"), Optional.empty(), DueDateInput.keep()));
        });
        test("US10 status changes", () -> {
            App a = new App();
            a.user("ali");
            long id = a.tasks.addTask(a.lists.createList("Work"), "t", "LOW", "");
            rejects(StatusUnchangedException.class, () -> a.tasks.changeStatus(id, TaskStatus.INCOMPLETE));
            a.tasks.changeStatus(id, TaskStatus.COMPLETED);
            rejects(StatusUnchangedException.class, () -> a.tasks.changeStatus(id, TaskStatus.COMPLETED));
            a.tasks.changeStatus(id, TaskStatus.INCOMPLETE);
            check(a.lists.viewLists().get(0).remainingCount() == 1);
        });
        test("US11 deletion confirmation through the CLI", () -> {
            App a = new App();
            a.user("ali");
            long list = a.lists.createList("Work");
            a.tasks.addTask(list, "t", "LOW", "");
            check(a.cli("8", "1", "n", "0").contains("Deletion cancelled."));
            check(a.tasks.viewTasks(list).size() == 1);
            a.cli("8", "1", "", "0");
            check(a.tasks.viewTasks(list).size() == 1);
            check(a.cli("8", "1", "y", "0").contains("Task deleted."));
            check(a.tasks.viewTasks(list).isEmpty());
        });
        test("US12 overdue filtering and sorting", () -> {
            App a = new App();
            a.user("ali");
            long work = a.lists.createList("Work"), home = a.lists.createList("Home");
            long late = a.tasks.addTask(home, "late", "LOW", "2027-01-15");
            long tieFirst = a.tasks.addTask(home, "tie1", "LOW", "2027-01-12");
            long tieSecond = a.tasks.addTask(work, "tie2", "LOW", "2027-01-12");
            long done = a.tasks.addTask(work, "done", "LOW", "2027-01-11");
            a.tasks.addTask(work, "due today", "LOW", "2027-01-20");
            a.tasks.addTask(work, "no date", "LOW", "");
            a.tasks.changeStatus(done, TaskStatus.COMPLETED);
            a.clock.day = LocalDate.of(2027, 1, 20);
            List<OverdueTask> result = a.tasks.overdueTasks();
            check(result.stream().map(t -> t.taskId().value()).toList().equals(List.of(tieFirst, tieSecond, late)));
            check(result.get(0).listName().value().equals("Home"));
        });
        test("CLI survives bad input and end of input", () -> {
            App a = new App();
            String out = a.cli("zzz", "2", "nobody", "password1", "1", "ali", "password1", "2", "ali", "password1",
                    "2", "3", "abc", "5", "99999999999999999999", "1", "");
            check(out.contains("Unknown choice.") && out.contains("Invalid username or password."));
            check(out.contains("You have no lists.") && out.contains("Not found.") && out.endsWith("Goodbye." + System.lineSeparator()));
        });

        test("repository failure differs from an empty result", () -> {
            UserRepository broken = new UserRepository() {
                public UserId nextId() { return new UserId(1); }
                public Optional<User> findByUsername(Username name) { throw new DataAccessException("down", null); }
                public void save(User user) { }
            };
            Session session = new Session();
            AuthService auth = new AuthService(broken, new Pbkdf2PasswordHasher(1000), session);
            App a = new App();
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            ConsoleIO io = new ConsoleIO(new BufferedReader(new StringReader("2\nali\npassword1\n0")), new PrintStream(bytes), null);
            new CommandLineInterface(io, auth, a.lists, a.tasks).run();
            check(bytes.toString().contains("Data could not be accessed") && !bytes.toString().contains("Invalid username"));
        });

        test("US8 view tasks: all fields, no due date, empty list", () -> {
            App a = new App();
            a.user("ali");
            long list = a.lists.createList("Work");
            check(a.cli("5", "1").contains("This list has no tasks."));
            a.tasks.addTask(list, "Dated", "HIGH", "2027-01-15");
            a.tasks.addTask(list, "Open", "LOW", "");
            String out = a.cli("5", "1");
            check(out.contains("[1] Dated | priority: HIGH | due: 2027-01-15 | status: unfinished"));
            check(out.contains("[2] Open | priority: LOW | due: No due date / \u0628\u062f\u0648\u0646 \u0645\u0647\u0644\u062a | status: unfinished"));
            check(a.cli("5", "99").contains("Not found. / \u0645\u0648\u0631\u062f \u06cc\u0627\u0641\u062a \u0646\u0634\u062f"));
        });
        test("US11 deletion in both statuses", () -> {
            App a = new App();
            a.user("ali");
            long list = a.lists.createList("Work");
            long open = a.tasks.addTask(list, "open", "LOW", "");
            long done = a.tasks.addTask(list, "done", "LOW", "");
            a.tasks.changeStatus(done, TaskStatus.COMPLETED);
            check(a.cli("8", "2", "n").contains("Deletion cancelled.") && a.tasks.viewTasks(list).size() == 2);
            a.tasks.deleteTask(open);
            a.tasks.deleteTask(done);
            check(a.tasks.viewTasks(list).isEmpty());
        });
        test("rejected operations leave data unchanged", () -> {
            App a = new App();
            a.user("ali");
            long list = a.lists.createList("Work");
            long id = a.tasks.addTask(list, "t", "LOW", "2027-01-20");
            String before = a.cli("2", "5", "1");
            rejects(ValidationException.class, () -> a.lists.createList(""));
            rejects(DuplicateListNameException.class, () -> a.lists.createList("Work"));
            rejects(ListNotEmptyException.class, () -> a.lists.deleteList(list));
            rejects(ValidationException.class, () -> a.tasks.addTask(list, "x", "LOW", "2000-01-01"));
            rejects(StatusUnchangedException.class, () -> a.tasks.changeStatus(id, TaskStatus.INCOMPLETE));
            rejects(ValidationException.class, () -> a.tasks.editTask(id, Optional.of("n"), Optional.of("?"), DueDateInput.remove()));
            rejects(NotFoundException.class, () -> a.tasks.deleteTask(99));
            check(a.cli("2", "5", "1").equals(before));
        });

        test("repository: empty result differs from read failure", () -> {
            FlakyLists repo = new FlakyLists();
            Session session = new Session();
            AuthService auth = new AuthService(new InMemoryUserRepository(), new Pbkdf2PasswordHasher(1000), session);
            auth.register("ali", pw());
            auth.login("ali", pw());
            TodoListService lists = new TodoListService(repo, new OwnedLists(repo, session));
            check(lists.viewLists().isEmpty());
            repo.readFails = true;
            failsToAccess(lists::viewLists);
        });
        test("repository: failed save or delete leaves data unchanged", () -> {
            FlakyLists repo = new FlakyLists();
            Session session = new Session();
            AuthService auth = new AuthService(new InMemoryUserRepository(), new Pbkdf2PasswordHasher(1000), session);
            auth.register("ali", pw());
            auth.login("ali", pw());
            OwnedLists owned = new OwnedLists(repo, session);
            TodoListService lists = new TodoListService(repo, owned);
            TaskService tasks = new TaskService(repo, owned, new MovableClock());
            long list = lists.createList("Work"), empty = lists.createList("Empty");
            long id = tasks.addTask(list, "old", "LOW", "2027-01-20");
            repo.writeFails = true;
            failsToAccess(() -> tasks.editTask(id, Optional.of("new"), Optional.of("HIGH"), DueDateInput.remove()));
            failsToAccess(() -> tasks.changeStatus(id, TaskStatus.COMPLETED));
            failsToAccess(() -> tasks.deleteTask(id));
            failsToAccess(() -> tasks.addTask(list, "x", "LOW", ""));
            failsToAccess(() -> lists.createList("Other"));
            failsToAccess(() -> lists.deleteList(empty));
            Task task = tasks.requireOwnedTask(id);
            check(task.title().value().equals("old") && task.priority() == Priority.LOW
                    && task.isIncomplete() && task.dueDate().isPresent());
            check(tasks.viewTasks(list).size() == 1 && lists.viewLists().size() == 2);
        });

        System.out.println(passed + " passed, " + failed + " failed");
        if (failed > 0) System.exit(1);
    }
}
