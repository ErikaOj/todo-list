package repository;

import java.util.*;
import model.*;

public final class InMemoryUserRepository implements UserRepository {
    private final Map<Username, User> users = new LinkedHashMap<>();
    private long lastId;

    @Override public UserId nextId() { return new UserId(++lastId); }
    @Override public Optional<User> findByUsername(Username username) { return Optional.ofNullable(users.get(username)); }
    @Override public void save(User user) { users.put(user.username(), user); }
}
