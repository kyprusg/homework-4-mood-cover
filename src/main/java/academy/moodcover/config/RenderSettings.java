package academy.moodcover.config;

import academy.moodcover.config.RenderOptions.AffineOption;
import academy.moodcover.config.RenderOptions.FunctionOption;
import academy.moodcover.geometry.AffineTransform;
import academy.moodcover.geometry.Variation;
import academy.moodcover.image.PngWriter;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.jspecify.annotations.Nullable;

/** Проверенные настройки запуска, собранные из CLI, JSON и дефолтов. */
public record RenderSettings(RenderConfig config, long seed, int threads, Path output) {

    private static final String DEFAULT_PRESET = "chill";
    private static final int DEFAULT_THREADS = 1;
    private static final long DEFAULT_SEED = 5L;
    private static final String DEFAULT_OUTPUT = "result.png";

    /** Выбирает значения по приоритету и проверяет итоговые настройки перед рендером. */
    public static RenderSettings resolve(RenderOptions cli, RenderOptions json) {
        var preset = MoodPreset.fromName(pick(cli.preset(), json.preset(), DEFAULT_PRESET));
        var palette = Palette.fromName(
                pick(cli.palette(), json.palette(), preset.palette().name()));
        int width = positive("--width", pick(cli.width(), json.width(), preset.width()));
        int height = positive("--height", pick(cli.height(), json.height(), preset.height()));
        int iterations = positive("--iterations", pick(cli.iterations(), json.iterations(), preset.iterations()));
        int threads = positive("--threads", pick(cli.threads(), json.threads(), DEFAULT_THREADS));
        long seed = pick(cli.seed(), json.seed(), DEFAULT_SEED);
        var output = Path.of(pick(cli.output(), json.output(), DEFAULT_OUTPUT));
        PngWriter.validateOutput(output);

        var functions = cli.functions() != null ? cli.functions() : json.functions();
        var affineParams = cli.affineParams() != null ? cli.affineParams() : json.affineParams();
        var config = new RenderConfig(
                width, height, iterations, affines(affineParams, preset, palette), variations(functions, preset));
        return new RenderSettings(config, seed, threads, output);
    }

    /** Возвращает первое явно заданное значение или запасной вариант. */
    private static <T> T pick(@Nullable T cli, @Nullable T json, T fallback) {
        if (cli != null) {
            return cli;
        }
        return json != null ? json : fallback;
    }

    /** Сообщает имя параметра, если его значение должно быть больше нуля. */
    private static int positive(String name, int value) {
        if (value <= 0) {
            throw new IllegalArgumentException(name + " должен быть больше 0");
        }
        return value;
    }

    /** Преобразует имена и веса в вариации, которые может применить рендерер. */
    private static List<WeightedVariation> variations(@Nullable List<FunctionOption> options, MoodPreset preset) {
        if (options == null) {
            return preset.variations();
        }
        if (options.isEmpty()) {
            throw new IllegalArgumentException("Список --functions не может быть пустым");
        }

        var variations = new ArrayList<WeightedVariation>();
        for (var option : options) {
            var name = option.name();
            var weight = option.weight();
            if (name == null || name.isBlank()) {
                throw new IllegalArgumentException("Для трансформации нужно указать name");
            }
            if (weight == null || !Double.isFinite(weight) || weight <= 0) {
                throw new IllegalArgumentException(
                        "Вес трансформации " + name + " должен быть положительным и конечным");
            }
            variations.add(new WeightedVariation(variation(name), weight));
        }
        return variations;
    }

    /** Сопоставляет пользовательское имя с поддерживаемой вариацией. */
    private static Variation variation(String name) {
        try {
            return Variation.valueOf(name.strip().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("unknown transformation: " + name, e);
        }
    }

    /** Берёт карты из настроек или пресета и раскрашивает их выбранной палитрой. */
    private static List<ColoredAffine> affines(
            @Nullable List<AffineOption> options, MoodPreset preset, Palette palette) {
        var transforms = options == null
                ? preset.transforms()
                : options.stream()
                        .map(option -> new AffineTransform(
                                option.a(), option.b(), option.c(), option.d(), option.e(), option.f()))
                        .toList();
        if (transforms.isEmpty()) {
            throw new IllegalArgumentException("Список --affine-params не может быть пустым");
        }

        var affines = new ArrayList<ColoredAffine>(transforms.size());
        for (var transform : transforms) {
            affines.add(new ColoredAffine(transform, palette.colorAt(affines.size())));
        }
        return affines;
    }
}
