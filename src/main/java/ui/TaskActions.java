package ui;

import java.util.*;
import model.*;
import service.*;

final class TaskActions {
    private final ConsoleIO io;
    private final TodoListService lists;
    private final TaskService tasks;

    TaskActions(ConsoleIO io, TodoListService lists, TaskService tasks) {
        this.io = io;
        this.lists = lists;
        this.tasks = tasks;
    }

    Map<String, Runnable> commands() {
        return Map.of("4", this::addTask, "5", this::viewTasks, "6", this::editTask,
                "7", this::changeStatus, "8", this::deleteTask, "9", this::viewOverdue);
    }

    private void addTask() {
        long listId = Input.askId(io, "List ID");
        lists.requireOwnedList(listId);
        String title = io.ask("Title");
        String priority = io.ask("Priority (LOW/MEDIUM/HIGH)");
        String dueDate = io.ask("Due date YYYY-MM-DD (Enter for none)");
        io.println("Task added with ID " + tasks.addTask(listId, title, priority, dueDate) + ".");
    }

    private void viewTasks() {
        List<Task> found = tasks.viewTasks(Input.askId(io, "List ID"));
        if (found.isEmpty()) io.println("This list has no tasks.");
        for (Task task : found) io.println(describe(task));
    }

    private static String describe(Task task) {
        return "[%d] %s | priority: %s | due: %s | status: %s".formatted(task.id().value(), task.title().value(),
                task.priority(), task.dueDate().map(d -> d.value().toString()).orElse("No due date / \u0628\u062f\u0648\u0646 \u0645\u0647\u0644\u062a"),
                task.isIncomplete() ? "unfinished" : "completed");
    }

    private void editTask() {
        long taskId = Input.askId(io, "Task ID");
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
        long taskId = Input.askId(io, "Task ID");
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
        long taskId = Input.askId(io, "Task ID");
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
