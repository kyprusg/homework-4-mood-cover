package academy.moodcover.config;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonSetter;
import com.fasterxml.jackson.annotation.Nulls;
import java.util.List;
import org.jspecify.annotations.Nullable;

/** Параметры из одного источника. Пропущенные значения заполнятся при объединении настроек. */
public record RenderOptions(
        @Nullable Integer width,
        @Nullable Integer height,
        @Nullable Integer iterations,
        @Nullable Long seed,
        @Nullable Integer threads,
        @Nullable String output,
        @Nullable String preset,
        @Nullable String palette,
        @JsonSetter(contentNulls = Nulls.FAIL) @Nullable List<FunctionOption> functions,
        @JsonSetter(contentNulls = Nulls.FAIL) @Nullable List<AffineOption> affineParams) {

    public RenderOptions {
        functions = functions == null ? null : List.copyOf(functions);
        affineParams = affineParams == null ? null : List.copyOf(affineParams);
    }

    /** Создаёт источник без явно заданных параметров. */
    public static RenderOptions empty() {
        return new RenderOptions(null, null, null, null, null, null, null, null, null, null);
    }

    /** Имя вариации и её вес в одном источнике настроек. */
    public record FunctionOption(
            @Nullable String name, @Nullable Double weight) {}

    /** Коэффициенты одной аффинной карты в JSON-конфиге. */
    public record AffineOption(
            @JsonProperty(required = true) double a,
            @JsonProperty(required = true) double b,
            @JsonProperty(required = true) double c,
            @JsonProperty(required = true) double d,
            @JsonProperty(required = true) double e,
            @JsonProperty(required = true) double f) {}
}
