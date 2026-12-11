package academy.moodcover.cli;

import academy.moodcover.config.JsonConfigReader;
import academy.moodcover.config.RenderOptions;
import academy.moodcover.config.RenderOptions.AffineOption;
import academy.moodcover.config.RenderOptions.FunctionOption;
import academy.moodcover.config.RenderSettings;
import academy.moodcover.image.PngWriter;
import academy.moodcover.render.FlameRenderer;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

/** Принимает флаги, собирает настройки и запускает генерацию PNG. */
@Command(
        name = "mood-cover",
        mixinStandardHelpOptions = true,
        subcommands = BenchmarkCommand.class,
        description = "Генерирует PNG-обложку методом Fractal Flame.")
public final class RenderCommand implements Callable<Integer> {

    private static final Logger LOG = LoggerFactory.getLogger(RenderCommand.class);
    private static final int AFFINE_COEFFICIENTS = 6;

    @Option(names = "--width", description = "Ширина изображения в пикселях")
    private @Nullable Integer width;

    @Option(names = "--height", description = "Высота изображения в пикселях")
    private @Nullable Integer height;

    @Option(names = "--iterations", description = "Число шагов после разогрева")
    private @Nullable Integer iterations;

    @Option(names = "--seed", description = "Начальное значение генератора случайных чисел")
    private @Nullable Long seed;

    @Option(names = "--threads", description = "Число потоков")
    private @Nullable Integer threads;

    @Option(names = "--output", description = "Путь к PNG")
    private @Nullable String output;

    @Option(names = "--config", description = "Путь к JSON-конфигу")
    private @Nullable Path configPath;

    @Option(names = "--functions", description = "Вариации в формате имя:вес,имя:вес")
    private @Nullable String functions;

    @Option(names = "--affine-params", description = "Аффинные карты в формате a,b,c,d,e,f;a,b,c,d,e,f")
    private @Nullable String affineParams;

    @Option(names = "--preset", description = "Настроение: chill, energy, focus, party")
    private @Nullable String preset;

    @Option(names = "--palette", description = "Цвета: warm, cold, neon, pastel, mono")
    private @Nullable String palette;

    /** Читает заданные источники и возвращает итоговые настройки. */
    public RenderSettings resolveSettings() throws IOException {
        var path = configPath;
        var json = path == null ? RenderOptions.empty() : JsonConfigReader.read(path);
        var cli = new RenderOptions(
                width,
                height,
                iterations,
                seed,
                threads,
                output,
                preset,
                palette,
                parseFunctions(functions),
                parseAffines(affineParams));
        return RenderSettings.resolve(cli, json);
    }

    /** Запускает рендер и возвращает код завершения для CLI. */
    @Override
    public Integer call() {
        RenderSettings settings;
        try {
            settings = resolveSettings();
        } catch (IllegalArgumentException | IOException e) {
            System.err.println("Error: " + e.getMessage());
            return CommandLine.ExitCode.USAGE;
        }

        try {
            var config = settings.config();
            LOG.info("Начинаю рендер {}x{}, итераций: {}", config.width(), config.height(), config.iterationCount());
            var image = new FlameRenderer().render(config, settings.seed(), settings.threads());
            LOG.info("Рендер завершён, сохраняю PNG");
            PngWriter.write(image, settings.output());
            System.out.println("PNG сохранён: " + settings.output());
            return CommandLine.ExitCode.OK;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.err.println("Error: рендер прерван");
            return CommandLine.ExitCode.SOFTWARE;
        } catch (IllegalStateException e) {
            System.err.println("Error: " + e.getMessage());
            return CommandLine.ExitCode.SOFTWARE;
        } catch (IOException e) {
            System.err.println("Error: не удалось записать PNG: " + e.getMessage());
            return CommandLine.ExitCode.SOFTWARE;
        }
    }

    /** Разбивает список на пары имени вариации и её веса. */
    private static @Nullable List<FunctionOption> parseFunctions(@Nullable String value) {
        if (value == null) {
            return null;
        }
        if (value.isBlank()) {
            return List.of();
        }

        var options = new ArrayList<FunctionOption>();
        for (String item : value.split(",", -1)) {
            var pair = item.split(":", -1);
            if (pair.length != 2 || pair[0].isBlank()) {
                throw new IllegalArgumentException("--functions ожидает имя:вес, получено: " + item);
            }
            options.add(new FunctionOption(pair[0].strip(), decimal("--functions", pair[1])));
        }
        return options;
    }

    /** Разбивает список на карты и читает шесть коэффициентов каждой карты. */
    private static @Nullable List<AffineOption> parseAffines(@Nullable String value) {
        if (value == null) {
            return null;
        }
        if (value.isBlank()) {
            return List.of();
        }

        var options = new ArrayList<AffineOption>();
        for (String item : value.split(";", -1)) {
            var parts = item.split(",", -1);
            if (parts.length != AFFINE_COEFFICIENTS) {
                throw new IllegalArgumentException("--affine-params ожидает шесть коэффициентов на карту: " + item);
            }

            var coefficients = new double[AFFINE_COEFFICIENTS];
            for (int i = 0; i < coefficients.length; i++) {
                coefficients[i] = decimal("--affine-params", parts[i]);
            }
            options.add(affineOption(coefficients));
        }
        return options;
    }

    /** Сохраняет порядок коэффициентов a, b, c, d, e, f. */
    @SuppressWarnings("checkstyle:MagicNumber")
    private static AffineOption affineOption(double[] coefficients) {
        return new AffineOption(
                coefficients[0], coefficients[1], coefficients[2], coefficients[3], coefficients[4], coefficients[5]);
    }

    /** Разбирает число и указывает, из какого флага оно пришло. */
    private static double decimal(String option, String value) {
        try {
            return Double.parseDouble(value.strip());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(option + ": ожидается число, получено: " + value, e);
        }
    }
}
