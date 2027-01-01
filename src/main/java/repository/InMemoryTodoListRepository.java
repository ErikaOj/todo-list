package repository;

import java.util.*;
import model.*;

public final class InMemoryTodoListRepository implements TodoListRepository {
    private final Map<ListId, TodoList> lists = new LinkedHashMap<>();
    private long lastListId, lastTaskId;

    @Override public ListId nextListId() { return new ListId(++lastListId); }
    @Override public TaskId nextTaskId() { return new TaskId(++lastTaskId); }
    @Override public List<TodoList> findByOwner(UserId owner) {
        return lists.values().stream().filter(l -> l.isOwnedBy(owner)).map(TodoList::copy).toList();
    }
    @Override public void save(TodoList list) { lists.put(list.id(), list.copy()); }
    @Override public void delete(ListId id) { lists.remove(id); }
}
