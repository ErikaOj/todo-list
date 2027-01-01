package service;

import java.util.LinkedHashMap;
import java.util.Map;
import model.*;

public final class InMemoryStore {
    final Map<Username, User> users = new LinkedHashMap<>();
    final Map<ListId, TodoList> lists = new LinkedHashMap<>();
    private long lastUserId, lastListId, lastTaskId;

    UserId nextUserId() { return new UserId(++lastUserId); }
    ListId nextListId() { return new ListId(++lastListId); }
    TaskId nextTaskId() { return new TaskId(++lastTaskId); }
}
