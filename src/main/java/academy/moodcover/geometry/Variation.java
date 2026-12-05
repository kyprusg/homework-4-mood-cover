package academy.moodcover.geometry;

/** Нелинейные преобразования из алгоритма Fractal Flame. */
public enum Variation {
    SINUSOIDAL,
    SPHERICAL,
    SWIRL,
    HORSESHOE;

    /** Преобразует точку по формуле выбранной вариации. */
    public Point apply(Point point) {
        double x = point.x();
        double y = point.y();
        double radiusSquared = x * x + y * y;

        return switch (this) {
            case SINUSOIDAL -> new Point(Math.sin(x), Math.sin(y));
            case SPHERICAL -> spherical(point, radiusSquared);
            case SWIRL -> swirl(point, radiusSquared);
            case HORSESHOE -> horseshoe(point, Math.sqrt(radiusSquared));
        };
    }

    /** Делит обе координаты на квадрат расстояния до начала координат. */
    private static Point spherical(Point point, double radiusSquared) {
        if (radiusSquared == 0) {
            return point;
        }
        return new Point(point.x() / radiusSquared, point.y() / radiusSquared);
    }

    /** Закручивает плоскость с учётом расстояния от начала координат. */
    private static Point swirl(Point point, double radiusSquared) {
        double sin = Math.sin(radiusSquared);
        double cos = Math.cos(radiusSquared);
        return new Point(point.x() * sin - point.y() * cos, point.x() * cos + point.y() * sin);
    }

    /** Удваивает полярный угол, сохраняя расстояние до начала координат. */
    private static Point horseshoe(Point point, double radius) {
        if (radius == 0) {
            return point;
        }
        double x = point.x();
        double y = point.y();
        return new Point((x - y) * (x + y) / radius, 2 * x * y / radius);
    }
}
