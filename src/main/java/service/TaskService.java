package service;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import model.*;
import model.DomainException.*;
import repository.TodoListRepository;

public final class TaskService {
    private final TodoListRepository repository;
    private final OwnedLists owned;
    private final Clock clock;

    public TaskService(TodoListRepository repository, OwnedLists owned, Clock clock) {
        this.repository = repository;
        this.owned = owned;
        this.clock = clock;
    }

    public long addTask(long listId, String title, String priority, String dueDate) {
        TodoList list = owned.require(listId);
        TaskTitle taskTitle = TaskTitle.of(title);
        Priority taskPriority = Priority.parse(priority);
        Optional<DueDate> date = dueDate == null || dueDate.isBlank()
                ? Optional.empty() : Optional.of(DueDate.parse(dueDate));
        LocalDate today = today();
        if (date.isPresent() && date.get().isBefore(today)) {
            throw new ValidationException("Due date cannot be before today.");
        }
        Task task = list.addTask(repository.nextTaskId(), taskTitle, taskPriority, date, today);
        repository.save(list);
        return task.id().value();
    }

    public List<Task> viewTasks(long listId) { return owned.require(listId).tasks(); }

    public Task requireOwnedTask(long taskId) {
        return owned.containing(taskId).tasks().stream().filter(t -> t.id().value() == taskId)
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
        TodoList list = owned.containing(taskId);
        list.editTask(task.id(), changes, today());
        repository.save(list);
    }

    public void changeStatus(long taskId, TaskStatus target) {
        Task task = requireOwnedTask(taskId);
        TodoList list = owned.containing(taskId);
        list.changeTaskStatus(task.id(), target);
        repository.save(list);
    }

    public void deleteTask(long taskId) {
        Task task = requireOwnedTask(taskId);
        TodoList list = owned.containing(taskId);
        list.removeTask(task.id());
        repository.save(list);
    }

    public List<OverdueTask> overdueTasks() {
        LocalDate today = today();
        return owned.all().stream()
                .flatMap(list -> list.overdueTasks(today).stream().map(task -> OverdueTask.from(list, task)))
                .sorted(OverdueTask.byDueDateThenId()).toList();
    }

    private LocalDate today() { return LocalDate.now(clock); }
}
