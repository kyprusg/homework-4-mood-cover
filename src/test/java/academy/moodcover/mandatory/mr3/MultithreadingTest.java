package academy.moodcover.mandatory.mr3;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import academy.moodcover.config.RenderDefaults;
import academy.moodcover.render.FlameRenderer;
import academy.moodcover.support.CliRunner;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Обязательные тесты многопоточности и benchmark. */
@DisplayName("MR3. Многопоточность и benchmark")
class MultithreadingTest {

    private static final int WIDTH = 160;
    private static final int HEIGHT = 100;
    private static final int ITERATIONS = 20003;
    private static final long SEED = 42;

    /** Проверяет многопоточный запуск через CLI и готовый PNG. */
    @ParameterizedTest
    @ValueSource(ints = {2, 4})
    @DisplayName("Рендер на {0} потоках даёт непустое изображение")
    void multithreadedRenderProducesNonEmptyImage(int threads, @TempDir Path directory) throws IOException {
        var path = directory.resolve("cover.png");
        var result = CliRunner.run(
                "--threads",
                String.valueOf(threads),
                "--width",
                String.valueOf(WIDTH),
                "--height",
                String.valueOf(HEIGHT),
                "--iterations",
                String.valueOf(ITERATIONS),
                "--output",
                path.toString());

        assertEquals(0, result.exitCode(), result.toString());
        var image = ImageIO.read(path.toFile());
        assertEquals(WIDTH, image.getWidth());
        assertEquals(HEIGHT, image.getHeight());
        assertTrue(Arrays.stream(pixels(image)).anyMatch(rgb -> (rgb & 0xFFFFFF) != 0));
    }

    /**
     * Проверяет одновременные вызовы одного рендерера и сравнивает результат с последовательным запуском того же
     * режима.
     */
    @Test
    @DisplayName("Одновременные вызовы рендерера завершаются корректно")
    void noConcurrencyExceptions() throws InterruptedException, ExecutionException {
        var renderer = new FlameRenderer();
        var config = RenderDefaults.create(WIDTH, HEIGHT, ITERATIONS);
        var expected = pixels(renderer.render(config, SEED, 4));
        Callable<BufferedImage> render = () -> renderer.render(config, SEED, 4);

        try (var executor = Executors.newFixedThreadPool(2)) {
            for (var result : executor.invokeAll(List.of(render, render))) {
                assertArrayEquals(expected, pixels(result.get()));
            }
        }
    }

    /** Сравнивает все пиксели двух запусков с одинаковыми настройками. */
    @Test
    @DisplayName("Одинаковые конфиг, seed и число потоков дают одинаковый результат")
    void resultIsReproducibleForFixedThreadCount() throws InterruptedException {
        var renderer = new FlameRenderer();
        var config = RenderDefaults.create(WIDTH, HEIGHT, ITERATIONS);

        assertArrayEquals(pixels(renderer.render(config, SEED, 4)), pixels(renderer.render(config, SEED, 4)));
    }

    /** Сверяет режим с одним потоком с прежним API рендерера. */
    @Test
    void oneThreadMatchesOriginalRenderer() throws InterruptedException {
        var renderer = new FlameRenderer();
        var config = RenderDefaults.create(WIDTH, HEIGHT, ITERATIONS);

        assertArrayEquals(pixels(renderer.render(config, new Random(SEED))), pixels(renderer.render(config, SEED, 1)));
    }

    /** Запускает benchmark через CLI и проверяет отчёт, базовое ускорение и PNG. */
    @Test
    @DisplayName("Benchmark-отчёт содержит строки для 1, 2, 4 и 8 потоков со временем и speedup")
    void benchmarkReportHasAllThreadCounts(@TempDir Path directory) throws IOException {
        var config = Files.writeString(directory.resolve("cover.json"), """
            {"width":160,"height":100,"iterations":5001,"seed":42}
            """);
        var report = directory.resolve("benchmark.md");
        var result = CliRunner.run(
                "benchmark", "--config", config.toString(), "--threads", "1,2,4,8", "--output", report.toString());

        assertEquals(0, result.exitCode(), result.toString());
        var markdown = Files.readString(report);
        assertTrue(markdown.contains("| Threads | Time ms | Speedup |"));
        assertTrue(markdown.contains("- Seed 42"));
        assertTrue(markdown.contains("benchmark.png"));
        var rows =
                markdown.lines().filter(line -> line.matches("\\| \\d+ \\|.*")).toList();
        assertEquals(4, rows.size());
        for (int i = 0; i < rows.size(); i++) {
            int threads = List.of(1, 2, 4, 8).get(i);
            assertTrue(rows.get(i).matches("\\| " + threads + " \\| \\d+\\.\\d{3} \\| \\d+\\.\\d{2} \\|"));
        }
        assertTrue(rows.getFirst().endsWith("| 1.00 |"));
        var image = ImageIO.read(directory.resolve("benchmark.png").toFile());
        assertEquals(160, image.getWidth());
        assertEquals(100, image.getHeight());
    }

    /** Проверяет, что без однопоточной базы benchmark завершается с ошибкой. */
    @Test
    void benchmarkRequiresSingleThreadBaseline(@TempDir Path directory) {
        var output = directory.resolve("benchmark.md");
        var result = CliRunner.run("benchmark", "--threads", "2,4", "--output", output.toString());

        assertEquals(2, result.exitCode(), result.toString());
        assertTrue(result.stderr().contains("--threads"));
        assertTrue(Files.notExists(output));
    }

    /** Возвращает пиксели по строкам для сравнения изображений. */
    private static int[] pixels(BufferedImage image) {
        return image.getRGB(0, 0, image.getWidth(), image.getHeight(), null, 0, image.getWidth());
    }
}
