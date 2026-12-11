package academy.moodcover.cli;

import academy.moodcover.benchmark.BenchmarkRunner;
import academy.moodcover.config.JsonConfigReader;
import academy.moodcover.config.RenderOptions;
import academy.moodcover.config.RenderSettings;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.Callable;
import org.jspecify.annotations.Nullable;
import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

/** Принимает аргументы benchmark и запускает замеры на общей конфигурации рендера. */
@Command(name = "benchmark", mixinStandardHelpOptions = true, description = "Сравнивает время рендера.")
public final class BenchmarkCommand implements Callable<Integer> {

    @Option(names = "--config", description = "Путь к JSON-конфигу рендера")
    private @Nullable Path configPath;

    @Option(names = "--threads", split = ",", defaultValue = "1,2,4,8", description = "Числа потоков через запятую")
    private List<Integer> threads = List.of();

    @Option(names = "--output", defaultValue = "benchmark.md", description = "Путь к отчёту Markdown")
    private Path output = Path.of("benchmark.md");

    /** Собирает параметры одной обложки и возвращает код выполнения замера. */
    @Override
    public Integer call() {
        try {
            var path = configPath;
            var options = path == null ? RenderOptions.empty() : JsonConfigReader.read(path);
            var settings = RenderSettings.resolve(RenderOptions.empty(), options);
            new BenchmarkRunner().run(settings, threads, output);
            System.out.println("Отчёт сохранён: " + output);
            return CommandLine.ExitCode.OK;
        } catch (IllegalArgumentException e) {
            System.err.println("Error: " + e.getMessage());
            return CommandLine.ExitCode.USAGE;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.err.println("Error: benchmark прерван");
            return CommandLine.ExitCode.SOFTWARE;
        } catch (IOException | IllegalStateException e) {
            System.err.println("Error: " + e.getMessage());
            return CommandLine.ExitCode.SOFTWARE;
        }
    }
}
