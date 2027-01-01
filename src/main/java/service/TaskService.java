package service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import model.*;
import model.DomainException.*;

public final class TaskService {
    private final InMemoryStore store;
    private final TodoListService lists;
    private final Clock clock;

    public TaskService(InMemoryStore store, TodoListService lists, Clock clock) {
        this.store = store;
        this.lists = lists;
        this.clock = clock;
    }

    public long addTask(long listId, String title, String priority, String dueDate) {
        TodoList list = lists.requireOwnedList(listId);
        TaskTitle taskTitle = TaskTitle.of(title);
        Priority taskPriority = Priority.parse(priority);
        Optional<DueDate> date = dueDate == null || dueDate.isBlank()
                ? Optional.empty() : Optional.of(DueDate.parse(dueDate));
        LocalDate today = today();
        if (date.isPresent() && date.get().isBefore(today)) {
            throw new ValidationException("Due date cannot be before today.");
        }
        return list.addTask(store.nextTaskId(), taskTitle, taskPriority, date, today).id().value();
    }

    public List<Task> viewTasks(long listId) { return lists.requireOwnedList(listId).tasks(); }

    public Task requireOwnedTask(long taskId) {
        return listContaining(taskId).tasks().stream().filter(t -> t.id().value() == taskId)
                .findFirst().orElseThrow(NotFoundException::new);
    }

    public Task requireEditableTask(long taskId) {
        Task task = requireOwnedTask(taskId);
        if (!task.isIncomplete()) throw new TaskNotEditableException();
        return task;
    }

    public void editTask(long taskId, Optional<String> title, Optional<String> priority, DueDateInput dueDate) {
        Task task = requireEditableTask(taskId);
        DueDateChange dateChange = switch (dueDate.action()) {
            case KEEP -> new DueDateChange.Keep();
            case REMOVE -> new DueDateChange.Remove();
            case SET -> new DueDateChange.SetTo(DueDate.parse(dueDate.text()));
        };
        TaskChanges changes = new TaskChanges(title.map(TaskTitle::of), priority.map(Priority::parse), dateChange);
        listContaining(taskId).editTask(task.id(), changes, today());
    }

    public void changeStatus(long taskId, TaskStatus target) {
        Task task = requireOwnedTask(taskId);
        listContaining(taskId).changeTaskStatus(task.id(), target);
    }

    public void deleteTask(long taskId) {
        Task task = requireOwnedTask(taskId);
        listContaining(taskId).removeTask(task.id());
    }

    public List<OverdueTask> overdueTasks() {
        LocalDate today = today();
        return lists.ownLists().stream()
                .flatMap(list -> list.overdueTasks(today).stream().map(task -> OverdueTask.from(list, task)))
                .sorted(OverdueTask.byDueDateThenId()).toList();
    }

    private TodoList listContaining(long taskId) {
        return lists.ownLists().stream()
                .filter(l -> l.tasks().stream().anyMatch(t -> t.id().value() == taskId))
                .findFirst().orElseThrow(NotFoundException::new);
    }

    private LocalDate today() { return LocalDate.now(clock); }
}
