package service;

import model.*;
import model.DomainException.*;
import repository.UserRepository;

public final class AuthService {
    private final UserRepository users;
    private final PasswordHasher hasher;
    private final Session session;

    public AuthService(UserRepository users, PasswordHasher hasher, Session session) {
        this.users = users;
        this.session = session;
        this.hasher = hasher;
    }

    public void register(String username, char[] password) {
        requireGuest();
        Username name = Username.of(username);
        RawPassword raw = RawPassword.of(password);
        if (users.findByUsername(name).isPresent()) throw new UsernameTakenException();
        PasswordHash hash = hasher.hash(raw);
        users.save(User.register(users.nextId(), name, hash));
    }

    public void login(String username, char[] password) {
        requireGuest();
        User user;
        RawPassword raw;
        try {
            user = users.findByUsername(Username.of(username)).orElse(null);
            raw = RawPassword.of(password);
        } catch (ValidationException e) {
            throw new InvalidCredentialsException();
        }
        if (user == null || !hasher.matches(raw, user.passwordHash())) throw new InvalidCredentialsException();
        session.start(user);
    }

    public void logout() {
        session.requireUser();
        session.end();
    }

    public boolean isLoggedIn() { return session.isActive(); }
    public String currentUsername() { return session.requireUser().username().value(); }

    private void requireGuest() {
        if (session.isActive()) throw new ValidationException("Log out first.");
    }
}
