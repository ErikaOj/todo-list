package repository;

import java.util.Optional;
import model.*;

public interface UserRepository {
    UserId nextId();

    Optional<User> findByUsername(Username username);

    void save(User user);
}
