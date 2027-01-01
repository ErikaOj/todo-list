package model;

import java.util.Comparator;

public record OverdueTask(TaskId taskId, ListName listName, TaskTitle title, Priority priority, DueDate dueDate) {
    public static OverdueTask from(TodoList list, Task task) {
        return new OverdueTask(task.id(), list.name(), task.title(), task.priority(), task.dueDate().orElseThrow());
    }

    public static Comparator<OverdueTask> byDueDateThenId() {
        return Comparator.comparing(OverdueTask::dueDate).thenComparing(OverdueTask::taskId);
    }
}
