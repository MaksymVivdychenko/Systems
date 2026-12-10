package drycleaner;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Таблиця результатів, що зберігається у файл .csv. */
public final class Table {
    // позначка UTF-8, щоб файл правильно відкривався в Excel
    private final StringBuilder text =
            new StringBuilder("\uFEFF");

    public Table(String... header) {
        row(header);
    }

    public void row(String... cells) {
        text.append(String.join(";", cells)).append('\n');
    }

    public void save(Path file) throws IOException {
        Files.writeString(file, text);
        System.out.println("збережено " + file);
    }
}
