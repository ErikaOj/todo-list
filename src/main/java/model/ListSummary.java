package model;

public record ListSummary(ListId id, ListName name, int remainingCount) {
    public static ListSummary from(TodoList list) {
        return new ListSummary(list.id(), list.name(), list.remainingTaskCount());
    }
}
