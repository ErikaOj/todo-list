package ui;

import java.util.*;
import model.*;
import service.*;

final class Input {
    static long askId(ConsoleIO io, String prompt) {
        try {
            return Long.parseLong(io.ask(prompt).strip());
        } catch (NumberFormatException e) {
            return -1;
        }
    }

}
