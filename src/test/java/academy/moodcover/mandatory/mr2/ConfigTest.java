package academy.moodcover.mandatory.mr2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import academy.moodcover.config.JsonConfigReader;
import academy.moodcover.config.RenderOptions.AffineOption;
import academy.moodcover.config.RenderOptions.FunctionOption;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Обязательные тесты конфигурации. */
@DisplayName("MR2. Конфигурация")
class ConfigTest {

    @ParameterizedTest
    @ValueSource(strings = {"--width", "--height", "--iterations", "--threads"})
    @Disabled("MR2: реализуй тест и удали эту строку")
    @DisplayName("Значение <= 0 для \"{0}\" отклоняется")
    void nonPositiveNumbersAreRejected(String option) {
        fail("Тест не реализован");
    }

    @Test
    @Disabled("MR2: реализуй тест и удали эту строку")
    @DisplayName("Пустой список трансформаций отклоняется")
    void emptyFunctionListIsRejected() {
        fail("Тест не реализован");
    }

    @Test
    @Disabled("MR2: реализуй тест и удали эту строку")
    @DisplayName("Неизвестная трансформация отклоняется с понятным сообщением")
    void unknownFunctionIsRejected() {
        fail("Тест не реализован");
    }

    @Test
    @Disabled("MR2: реализуй тест и удали эту строку")
    @DisplayName("Файл вывода без расширения .png отклоняется")
    void outputWithoutPngExtensionIsRejected() {
        fail("Тест не реализован");
    }

    /** Проверяет чтение настроек и сохранение пропущенных параметров. */
    @Test
    @DisplayName("Параметры читаются из JSON-конфига")
    void parametersAreReadFromJson(@TempDir Path directory) throws IOException {
        var path = Files.writeString(directory.resolve("cover.json"), """
            {
              "width": 640,
              "height": 400,
              "iterations": 12000,
              "seed": 42,
              "threads": 2,
              "output": "cover.png",
              "preset": "focus",
              "functions": [{"name": "swirl", "weight": 1.5}],
              "affineParams": [{"a": 0.5, "b": 0, "c": 0, "d": 0, "e": 0.5, "f": 0}]
            }
            """);

        var options = JsonConfigReader.read(path);

        assertEquals(640, options.width());
        assertEquals(400, options.height());
        assertEquals(12000, options.iterations());
        assertEquals(42L, options.seed());
        assertEquals(2, options.threads());
        assertEquals("cover.png", options.output());
        assertEquals("focus", options.preset());
        assertNull(options.palette());
        assertEquals(List.of(new FunctionOption("swirl", 1.5)), options.functions());
        assertEquals(List.of(new AffineOption(0.5, 0, 0, 0, 0.5, 0)), options.affineParams());
    }

    /** Проверяет, что ошибка разбора указывает на проблемный конфиг. */
    @Test
    @DisplayName("Невалидный JSON отклоняется")
    void invalidJsonIsRejected(@TempDir Path directory) throws IOException {
        var path = Files.writeString(directory.resolve("broken.json"), "{ \"width\": ");

        var error = assertThrows(IOException.class, () -> JsonConfigReader.read(path));
        assertTrue(error.getMessage().contains("Некорректный JSON-конфиг"));
        assertTrue(error.getMessage().contains("broken.json"));
    }

    @Test
    @Disabled("MR2: реализуй тест и удали эту строку")
    @DisplayName("Пропущенные в конфиге поля заполняются значениями по умолчанию")
    void defaultsFillTheGaps() {
        fail("Тест не реализован");
    }

    @Test
    @Disabled("MR2: реализуй тест и удали эту строку")
    @DisplayName("CLI важнее конфига: JSON threads=2 плюс --threads 4 дают 4")
    void cliOverridesJson() {
        fail("Тест не реализован");
    }
}
