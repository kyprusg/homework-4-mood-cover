package academy.moodcover;

import academy.moodcover.cli.RenderCommand;
import picocli.CommandLine;

/** Точка входа в MoodCover. */
public final class Main {

    private Main() {}

    /** Передаёт аргументы команде и возвращает системе код ошибки. */
    public static void main(String[] args) {
        int exitCode = new CommandLine(new RenderCommand()).execute(args);
        if (exitCode != CommandLine.ExitCode.OK) {
            System.exit(exitCode);
        }
    }
}
