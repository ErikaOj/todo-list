package service;

import java.util.List;
import model.*;
import model.DomainException.*;

public final class TodoListService {
    private final InMemoryStore store;
    private final AuthService auth;

    public TodoListService(InMemoryStore store, AuthService auth) {
        this.store = store;
        this.auth = auth;
    }

    public long createList(String rawName) {
        UserId owner = auth.requireUserId();
        ListName name = ListName.of(rawName);
        if (ownLists().stream().anyMatch(l -> l.name().equals(name))) throw new DuplicateListNameException();
        TodoList list = TodoList.create(store.nextListId(), owner, name);
        store.lists.put(list.id(), list);
        return list.id().value();
    }

    public List<ListSummary> viewLists() { return ownLists().stream().map(ListSummary::from).toList(); }

    public void deleteList(long listId) {
        TodoList list = requireOwnedList(listId);
        list.ensureDeletable();
        store.lists.remove(list.id());
    }

    public TodoList requireOwnedList(long listId) {
        return ownLists().stream().filter(l -> l.id().value() == listId).findFirst()
                .orElseThrow(NotFoundException::new);
    }

    List<TodoList> ownLists() {
        UserId owner = auth.requireUserId();
        return store.lists.values().stream().filter(l -> l.isOwnedBy(owner)).toList();
    }
}
