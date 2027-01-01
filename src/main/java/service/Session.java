package service;

import model.*;
import model.DomainException.AuthenticationRequiredException;

public final class Session {
    private User currentUser;

    void start(User user) { currentUser = user; }
    void end() { currentUser = null; }
    boolean isActive() { return currentUser != null; }

    User requireUser() {
        if (currentUser == null) throw new AuthenticationRequiredException();
        return currentUser;
    }
}
