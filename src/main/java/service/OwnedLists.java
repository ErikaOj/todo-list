package service;

import java.util.List;
import model.*;
import model.DomainException.NotFoundException;
import repository.TodoListRepository;

public final class OwnedLists {
    private final TodoListRepository repository;
    private final Session session;

    public OwnedLists(TodoListRepository repository, Session session) {
        this.repository = repository;
        this.session = session;
    }

    UserId ownerId() { return session.requireUser().id(); }
    List<TodoList> all() { return repository.findByOwner(ownerId()); }

    TodoList require(long listId) {
        return all().stream().filter(l -> l.id().value() == listId).findFirst().orElseThrow(NotFoundException::new);
    }

    TodoList containing(long taskId) {
        return all().stream().filter(l -> l.tasks().stream().anyMatch(t -> t.id().value() == taskId))
                .findFirst().orElseThrow(NotFoundException::new);
    }
}
