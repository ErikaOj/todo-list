package model;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public final class TodoList {
    private final ListId id;
    private final UserId ownerId;
    private final ListName name;
    private final Map<TaskId, Task> tasks = new LinkedHashMap<>();

    private TodoList(ListId id, UserId ownerId, ListName name) {
        this.id = Objects.requireNonNull(id);
        this.ownerId = Objects.requireNonNull(ownerId);
        this.name = Objects.requireNonNull(name);
    }

    public static TodoList create(ListId id, UserId ownerId, ListName name) { return new TodoList(id, ownerId, name); }

    public TodoList copy() {
        TodoList copy = new TodoList(id, ownerId, name);
        tasks.forEach((taskId, task) -> copy.tasks.put(taskId, task.copy()));
        return copy;
    }

    public ListId id() { return id; }
    public ListName name() { return name; }
    public boolean isOwnedBy(UserId userId) { return ownerId.equals(userId); }

    public Task addTask(TaskId taskId, TaskTitle title, Priority priority, Optional<DueDate> dueDate, LocalDate today) {
        if (tasks.containsKey(taskId)) throw new IllegalStateException("Duplicate task ID");
        Task task = Task.create(taskId, title, priority, dueDate, today);
        tasks.put(taskId, task);
        return task;
    }

    public List<Task> tasks() { return List.copyOf(tasks.values()); }
    public Optional<Task> findTask(TaskId taskId) { return Optional.ofNullable(tasks.get(taskId)); }

    public Task editTask(TaskId taskId, TaskChanges changes, LocalDate today) {
        Task task = requireTask(taskId);
        task.edit(changes, today);
        return task;
    }

    public Task changeTaskStatus(TaskId taskId, TaskStatus target) {
        Task task = requireTask(taskId);
        task.changeStatus(target);
        return task;
    }

    public void removeTask(TaskId taskId) {
        requireTask(taskId);
        tasks.remove(taskId);
    }

    public int remainingTaskCount() { return (int) tasks.values().stream().filter(Task::isIncomplete).count(); }
    public List<Task> overdueTasks(LocalDate today) { return tasks.values().stream().filter(t -> t.isOverdue(today)).toList(); }
    public boolean isEmpty() { return tasks.isEmpty(); }

    public void ensureDeletable() {
        if (!isEmpty()) throw new DomainException.ListNotEmptyException();
    }

    private Task requireTask(TaskId taskId) {
        return findTask(taskId).orElseThrow(DomainException.NotFoundException::new);
    }

    @Override public boolean equals(Object o) { return o instanceof TodoList other && id.equals(other.id); }
    @Override public int hashCode() { return id.hashCode(); }
}
