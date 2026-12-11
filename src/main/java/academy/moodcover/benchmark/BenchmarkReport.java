package academy.moodcover.benchmark;

import academy.moodcover.config.RenderSettings;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

/** Записывает Markdown с условиями замера и таблицей ускорений. */
final class BenchmarkReport {

    private BenchmarkReport() {}

    /** Замер для одного числа потоков в наносекундах. */
    record Measurement(int threads, long nanos) {}

    /** Записывает эффективные настройки, путь к PNG и замеры в порядке запуска. */
    static void write(Path report, Path png, RenderSettings settings, List<Measurement> measurements)
            throws IOException {
        var config = settings.config();
        var output = new StringBuilder("# MoodCover benchmark\n\n");
        output.append("- Размер ")
                .append(config.width())
                .append(" × ")
                .append(config.height())
                .append('\n');
        output.append("- Итераций ").append(config.iterationCount()).append('\n');
        output.append("- Seed ").append(settings.seed()).append('\n');
        output.append("- Вариации и веса: `").append(config.variations()).append("`\n");
        output.append("- Аффинные карты и RGB: `").append(config.affines()).append("`\n");
        output.append("- PNG (1 поток): `").append(png.getFileName()).append("`\n\n");
        output.append("На режим приходится один прогрев и один замер. Запись PNG вне замера.\n\n");
        output.append("| Threads | Time ms | Speedup |\n| ---: | ---: | ---: |\n");

        long baseline = measurements.stream()
                .filter(row -> row.threads() == 1)
                .findFirst()
                .orElseThrow()
                .nanos();
        for (var row : measurements) {
            double millis = (double) row.nanos() / TimeUnit.MILLISECONDS.toNanos(1);
            double speedup = (double) baseline / row.nanos();
            output.append(String.format(Locale.ROOT, "| %d | %.3f | %.2f |%n", row.threads(), millis, speedup));
        }
        Files.writeString(report, output);
    }
}
