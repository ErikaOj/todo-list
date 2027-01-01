package app;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import repository.*;
import service.*;
import ui.*;

public final class Main {
    public static void main(String[] args) {
        UserRepository users = new InMemoryUserRepository();
        TodoListRepository todoLists = new InMemoryTodoListRepository();
        Session session = new Session();
        OwnedLists owned = new OwnedLists(todoLists, session);

        AuthService auth = new AuthService(users, new Pbkdf2PasswordHasher(Pbkdf2PasswordHasher.DEFAULT_ITERATIONS), session);
        TodoListService lists = new TodoListService(todoLists, owned);
        TaskService tasks = new TaskService(todoLists, owned, Clock.systemDefaultZone());

        Charset charset = Charset.forName(System.getProperty("stdin.encoding", Charset.defaultCharset().name()));
        ConsoleIO io = new ConsoleIO(new BufferedReader(new InputStreamReader(System.in, charset)),
                new PrintStream(System.out, true, StandardCharsets.UTF_8),
                System.console());
        new CommandLineInterface(io, auth, lists, tasks).run();
    }
}
