package model;

import java.util.Objects;

public final class User {
    private final UserId id;
    private final Username username;
    private final PasswordHash passwordHash;

    private User(UserId id, Username username, PasswordHash passwordHash) {
        this.id = Objects.requireNonNull(id);
        this.username = Objects.requireNonNull(username);
        this.passwordHash = Objects.requireNonNull(passwordHash);
    }

    public static User register(UserId id, Username username, PasswordHash passwordHash) {
        return new User(id, username, passwordHash);
    }

    public UserId id() { return id; }
    public Username username() { return username; }
    public PasswordHash passwordHash() { return passwordHash; }

    @Override public boolean equals(Object o) { return o instanceof User other && id.equals(other.id); }
    @Override public int hashCode() { return id.hashCode(); }
}
