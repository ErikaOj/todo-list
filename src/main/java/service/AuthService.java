package service;

import model.*;
import model.DomainException.*;

public final class AuthService {
    private final InMemoryStore store;
    private final PasswordHasher hasher;
    private User currentUser;

    public AuthService(InMemoryStore store, PasswordHasher hasher) {
        this.store = store;
        this.hasher = hasher;
    }

    public void register(String username, char[] password) {
        requireGuest();
        Username name = Username.of(username);
        RawPassword raw = RawPassword.of(password);
        if (store.users.containsKey(name)) throw new UsernameTakenException();
        PasswordHash hash = hasher.hash(raw);
        store.users.put(name, User.register(store.nextUserId(), name, hash));
    }

    public void login(String username, char[] password) {
        requireGuest();
        User user;
        RawPassword raw;
        try {
            user = store.users.get(Username.of(username));
            raw = RawPassword.of(password);
        } catch (ValidationException e) {
            throw new InvalidCredentialsException();
        }
        if (user == null || !hasher.matches(raw, user.passwordHash())) throw new InvalidCredentialsException();
        currentUser = user;
    }

    public void logout() {
        requireUserId();
        currentUser = null;
    }

    public boolean isLoggedIn() { return currentUser != null; }

    public String currentUsername() {
        requireUserId();
        return currentUser.username().value();
    }

    UserId requireUserId() {
        if (currentUser == null) throw new AuthenticationRequiredException();
        return currentUser.id();
    }

    private void requireGuest() {
        if (currentUser != null) throw new ValidationException("Log out first.");
    }
}
