package ui;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import model.*;
import service.*;

public final class CommandLineInterface {
    private final ConsoleIO io;
    private final AuthService auth;
    private final TodoListService lists;
    private final TaskService tasks;

    public CommandLineInterface(ConsoleIO io, AuthService auth, TodoListService lists, TaskService tasks) {
        this.io = io;
        this.auth = auth;
        this.lists = lists;
        this.tasks = tasks;
    }

    public void run() {
        boolean running = true;
        try {
            while (running) {
                try {
                    running = auth.isLoggedIn() ? userMenu() : guestMenu();
                } catch (DomainException e) {
                    io.println(e.getMessage());
                }
            }
        } catch (ConsoleIO.InputClosed e) {
            io.println("");
        }
        io.println("Goodbye.");
    }

    private boolean guestMenu() {
        io.println("\n== Guest ==\n1) Register  2) Login  0) Exit");
        switch (io.ask("Choice").strip()) {
            case "1" -> withCredentials(auth::register, "Account created. You can now log in.");
            case "2" -> withCredentials(auth::login, "Logged in.");
            case "0" -> { return false; }
            default -> io.println("Unknown choice.");
        }
        return true;
    }

    private interface Credentials { void accept(String username, char[] password); }

    private void withCredentials(Credentials action, String success) {
        String username = io.ask("Username");
        char[] password = io.askPassword("Password");
        try {
            action.accept(username, password);
            io.println(success);
        } finally {
            Arrays.fill(password, '\0');
        }
    }

    private boolean userMenu() {
        io.println("""

                == %s ==
                Lists: 1) Create  2) View  3) Delete
                Tasks: 4) Add  5) View  6) Edit  7) Change status  8) Delete  9) Overdue
                L) Logout  0) Exit""".formatted(auth.currentUsername()));
        switch (io.ask("Choice").strip()) {
            case "1" -> io.println("List created with ID " + lists.createList(io.ask("List name")) + ".");
            case "2" -> viewLists();
            case "3" -> { lists.deleteList(askId("List ID")); io.println("List deleted."); }
            case "4" -> addTask();
            case "5" -> viewTasks();
            case "6" -> editTask();
            case "7" -> changeStatus();
            case "8" -> deleteTask();
            case "9" -> viewOverdue();
            case "l", "L" -> { auth.logout(); io.println("Logged out."); }
            case "0" -> { return false; }
            default -> io.println("Unknown choice.");
        }
        return true;
    }

    private long askId(String prompt) {
        try {
            return Long.parseLong(io.ask(prompt).strip());
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private void viewLists() {
        List<ListSummary> summaries = lists.viewLists();
        if (summaries.isEmpty()) io.println("You have no lists.");
        for (ListSummary s : summaries) {
            io.println("[%d] %s - unfinished tasks: %d".formatted(s.id().value(), s.name().value(), s.remainingCount()));
        }
    }

    private void addTask() {
        long listId = askId("List ID");
        lists.requireOwnedList(listId);
        String title = io.ask("Title");
        String priority = io.ask("Priority (LOW/MEDIUM/HIGH)");
        String dueDate = io.ask("Due date YYYY-MM-DD (Enter for none)");
        io.println("Task added with ID " + tasks.addTask(listId, title, priority, dueDate) + ".");
    }

    private void viewTasks() {
        List<Task> found = tasks.viewTasks(askId("List ID"));
        if (found.isEmpty()) io.println("This list has no tasks.");
        for (Task task : found) io.println(describe(task));
    }

    private static String describe(Task task) {
        return "[%d] %s | priority: %s | due: %s | status: %s".formatted(task.id().value(), task.title().value(),
                task.priority(), task.dueDate().map(d -> d.value().toString()).orElse("No due date / \u0628\u062f\u0648\u0646 \u0645\u0647\u0644\u062a"),
                task.isIncomplete() ? "unfinished" : "completed");
    }

    private void editTask() {
        long taskId = askId("Task ID");
        io.println(describe(tasks.requireEditableTask(taskId)));
        Optional<String> title = optional(io.ask("New title (Enter to keep)"));
        Optional<String> priority = optional(io.ask("New priority (Enter to keep)"));
        String date = io.ask("New due date (Enter to keep, - to remove)");
        DueDateInput dueDate = date.isEmpty() ? DueDateInput.keep()
                : date.strip().equals("-") ? DueDateInput.remove() : DueDateInput.set(date);
        tasks.editTask(taskId, title, priority, dueDate);
        io.println("Task updated.");
    }

    private static Optional<String> optional(String input) {
        return input.isEmpty() ? Optional.empty() : Optional.of(input);
    }

    private void changeStatus() {
        long taskId = askId("Task ID");
        tasks.requireOwnedTask(taskId);
        TaskStatus target = switch (io.ask("New status: 1) completed  2) unfinished").strip()) {
            case "1" -> TaskStatus.COMPLETED;
            case "2" -> TaskStatus.INCOMPLETE;
            default -> throw new DomainException.ValidationException("Unknown status. Nothing changed.");
        };
        tasks.changeStatus(taskId, target);
        io.println("Status changed.");
    }

    private void deleteTask() {
        long taskId = askId("Task ID");
        io.println(describe(tasks.requireOwnedTask(taskId)));
        if (io.ask("Delete this task? (y/N)").strip().equalsIgnoreCase("y")) {
            tasks.deleteTask(taskId);
            io.println("Task deleted.");
        } else {
            io.println("Deletion cancelled.");
        }
    }

    private void viewOverdue() {
        List<OverdueTask> overdue = tasks.overdueTasks();
        if (overdue.isEmpty()) io.println("No overdue tasks.");
        for (OverdueTask t : overdue) {
            io.println("[%d] %s | list: %s | priority: %s | due: %s".formatted(t.taskId().value(), t.title().value(),
                    t.listName().value(), t.priority(), t.dueDate().value()));
        }
    }
}
