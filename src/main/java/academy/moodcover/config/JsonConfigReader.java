package academy.moodcover.config;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Читает JSON и преобразует его в параметры одного источника. */
public final class JsonConfigReader {

    private static final JsonMapper JSON = JsonMapper.builder()
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
            .enable(DeserializationFeature.FAIL_ON_NULL_FOR_PRIMITIVES)
            .build();

    private JsonConfigReader() {}

    /** Читает один объект JSON из файла и сохраняет контекст ошибки разбора. */
    public static RenderOptions read(Path path) throws IOException {
        try (var input = Files.newInputStream(path)) {
            var options = JSON.readValue(input, RenderOptions.class);
            if (options == null) {
                throw new IOException("JSON-конфиг " + path + " должен содержать объект");
            }
            return options;
        } catch (JsonProcessingException e) {
            throw new IOException("Некорректный JSON-конфиг " + path + ": " + e.getOriginalMessage(), e);
        }
    }
}
