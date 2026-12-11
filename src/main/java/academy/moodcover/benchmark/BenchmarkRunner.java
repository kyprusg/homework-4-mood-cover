package academy.moodcover.benchmark;

import academy.moodcover.config.RenderSettings;
import academy.moodcover.image.PngWriter;
import academy.moodcover.render.FlameRenderer;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

/** Измеряет чистое время рендера на одинаковых настройках и сохраняет результат. */
public final class BenchmarkRunner {

    private static final String REPORT_EXTENSION = ".md";
    private final FlameRenderer renderer = new FlameRenderer();

    /** Сравнивает режимы с одним потоком, сохраняет базовый PNG и записывает отчёт. */
    public void run(RenderSettings settings, List<Integer> threadCounts, Path report)
            throws IOException, InterruptedException {
        validateThreadCounts(threadCounts);
        var png = imagePath(report);
        var measurements = new ArrayList<BenchmarkReport.Measurement>(threadCounts.size());
        for (int threads : threadCounts) {
            // Отдельный рендер прогревает JVM и не входит в измерение.
            renderer.render(settings.config(), settings.seed(), threads, false);
            long start = System.nanoTime();
            var image = renderer.render(settings.config(), settings.seed(), threads, false);
            long elapsed = Math.max(1L, System.nanoTime() - start);
            measurements.add(new BenchmarkReport.Measurement(threads, elapsed));

            if (threads == 1) {
                PngWriter.write(image, png);
            }
        }
        BenchmarkReport.write(report, png, settings, measurements);
    }

    /** Проверяет список режимов и наличие однопоточной базы для расчёта ускорения. */
    private static void validateThreadCounts(List<Integer> threadCounts) {
        if (!threadCounts.contains(1)
                || threadCounts.stream().anyMatch(threads -> threads <= 0)
                || new HashSet<>(threadCounts).size() != threadCounts.size()) {
            throw new IllegalArgumentException("--threads: нужны уникальные положительные числа, включая 1");
        }
    }

    /** По имени отчёта выбирает соседний файл для однопоточной обложки. */
    private static Path imagePath(Path report) {
        var name = report.getFileName();
        if (name == null) {
            throw new IllegalArgumentException("--output: нужен путь к отчёту .md");
        }
        var filename = name.toString();
        int stemLength = filename.length() - REPORT_EXTENSION.length();
        if (stemLength <= 0 || !filename.endsWith(REPORT_EXTENSION)) {
            throw new IllegalArgumentException("--output: нужен путь к отчёту .md");
        }
        return report.resolveSibling(filename.substring(0, stemLength) + ".png");
    }
}
