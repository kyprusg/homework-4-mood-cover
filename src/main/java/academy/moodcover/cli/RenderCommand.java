package academy.moodcover.cli;

import academy.moodcover.config.RenderDefaults;
import academy.moodcover.image.PngWriter;
import academy.moodcover.render.FlameRenderer;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Random;
import java.util.concurrent.Callable;
import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

/** Команда MR1. Собирает настройки, запускает рендер и передаёт изображение на запись. */
@Command(
        name = "mood-cover",
        mixinStandardHelpOptions = true,
        description = "Генерирует PNG-обложку методом Fractal Flame.")
public final class RenderCommand implements Callable<Integer> {

    @Option(names = "--width", description = "Ширина изображения в пикселях")
    private int width = 1920;

    @Option(names = "--height", description = "Высота изображения в пикселях")
    private int height = 1080;

    @Option(names = "--iterations", description = "Число шагов после разогрева")
    private int iterations = 2500;

    @Option(names = "--seed", description = "Начальное значение генератора случайных чисел")
    private long seed = 5;

    @Option(names = "--output", description = "Путь к PNG")
    private Path output = Path.of("result.png");

    /** Преобразует входные параметры в рендер и возвращает код завершения для CLI. */
    @Override
    public Integer call() {
        try {
            var config = RenderDefaults.create(width, height, iterations);
            PngWriter.validateOutput(output);
            var image = new FlameRenderer().render(config, new Random(seed));
            PngWriter.write(image, output);
            System.out.println("PNG сохранён: " + output);
            return CommandLine.ExitCode.OK;
        } catch (IllegalArgumentException e) {
            System.err.println("Error: " + e.getMessage());
            return CommandLine.ExitCode.USAGE;
        } catch (IOException e) {
            System.err.println("Error: не удалось записать PNG: " + e.getMessage());
            return CommandLine.ExitCode.SOFTWARE;
        }
    }
}
