package service;

import java.util.List;
import model.*;
import model.DomainException.*;
import repository.TodoListRepository;

public final class TodoListService {
    private final TodoListRepository repository;
    private final OwnedLists owned;

    public TodoListService(TodoListRepository repository, OwnedLists owned) {
        this.repository = repository;
        this.owned = owned;
    }

    public long createList(String rawName) {
        UserId owner = owned.ownerId();
        ListName name = ListName.of(rawName);
        if (owned.all().stream().anyMatch(l -> l.name().equals(name))) throw new DuplicateListNameException();
        TodoList list = TodoList.create(repository.nextListId(), owner, name);
        repository.save(list);
        return list.id().value();
    }

    public List<ListSummary> viewLists() { return owned.all().stream().map(ListSummary::from).toList(); }

    public void deleteList(long listId) {
        TodoList list = requireOwnedList(listId);
        list.ensureDeletable();
        repository.delete(list.id());
    }

    public TodoList requireOwnedList(long listId) { return owned.require(listId); }
}
