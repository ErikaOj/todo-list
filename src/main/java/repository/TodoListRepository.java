package repository;

import java.util.List;
import model.*;

public interface TodoListRepository {
    ListId nextListId();

    TaskId nextTaskId();

    List<TodoList> findByOwner(UserId owner);

    void save(TodoList list);

    void delete(ListId id);
}
