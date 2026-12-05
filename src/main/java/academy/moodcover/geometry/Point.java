package academy.moodcover.geometry;

/** Координаты точки на вещественной плоскости. */
public record Point(double x, double y) {

    /** Проверяет, что обе координаты конечны. */
    public boolean isFinite() {
        return Double.isFinite(x) && Double.isFinite(y);
    }
}
