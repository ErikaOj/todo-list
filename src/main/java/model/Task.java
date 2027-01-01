package model;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

public final class Task {
    private final TaskId id;
    private TaskTitle title;
    private Priority priority;
    private DueDate dueDate;
    private TaskStatus status = TaskStatus.INCOMPLETE;

    private Task(TaskId id, TaskTitle title, Priority priority, DueDate dueDate) {
        this.id = Objects.requireNonNull(id);
        this.title = Objects.requireNonNull(title);
        this.priority = Objects.requireNonNull(priority);
        this.dueDate = dueDate;
    }

    Task copy() {
        Task copy = new Task(id, title, priority, dueDate);
        copy.status = status;
        return copy;
    }

    static Task create(TaskId id, TaskTitle title, Priority priority, Optional<DueDate> dueDate, LocalDate today) {
        dueDate.ifPresent(date -> requireNotPast(date, today));
        return new Task(id, title, priority, dueDate.orElse(null));
    }

    void edit(TaskChanges changes, LocalDate today) {
        if (!isIncomplete()) throw new DomainException.TaskNotEditableException();
        DueDate newDueDate = dueDate;
        if (changes.dueDate() instanceof DueDateChange.SetTo set) {
            requireNotPast(set.date(), today);
            newDueDate = set.date();
        } else if (changes.dueDate() instanceof DueDateChange.Remove) {
            newDueDate = null;
        }
        title = changes.title().orElse(title);
        priority = changes.priority().orElse(priority);
        dueDate = newDueDate;
    }

    void changeStatus(TaskStatus target) {
        if (status == Objects.requireNonNull(target)) throw new DomainException.StatusUnchangedException();
        status = target;
    }

    private static void requireNotPast(DueDate date, LocalDate today) {
        if (date.isBefore(today)) throw new DomainException.ValidationException("Due date cannot be before today.");
    }

    public TaskId id() { return id; }
    public TaskTitle title() { return title; }
    public Priority priority() { return priority; }
    public Optional<DueDate> dueDate() { return Optional.ofNullable(dueDate); }
    public TaskStatus status() { return status; }
    public boolean isIncomplete() { return status == TaskStatus.INCOMPLETE; }

    public boolean isOverdue(LocalDate today) {
        return isIncomplete() && dueDate != null && dueDate.isBefore(today);
    }

    @Override public boolean equals(Object o) { return o instanceof Task other && id.equals(other.id); }
    @Override public int hashCode() { return id.hashCode(); }
}
