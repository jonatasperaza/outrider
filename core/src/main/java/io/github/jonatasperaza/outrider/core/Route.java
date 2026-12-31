package io.github.jonatasperaza.outrider.core;

/**
 * The way a travelling player is about to go. People follow gentle curves, so it bends the way they are turning now and
 * straightens out further ahead, where nobody can tell any more.
 *
 * @param speed blocks per second
 * @param angle where they are going now, in radians from east to south
 * @param turnRate radians per second
 */
record Route(double speed, double angle, double turnRate) {
    private static final double STRAIGHTENS_AFTER_SECONDS = 10;
    /** Turns slower than this are mostly a wobble. */
    private static final double WOBBLE = Math.toRadians(1.5);
    /** Someone who turns faster is changing direction and will not keep circling. */
    private static final double MAX_TURN_RATE = Math.toRadians(6);
    /** {@link Motion} averages over its window, so the player has kept turning for half of it since. */
    private static final double DELAY_SECONDS = 2.5;

    static Route of(Motion motion) {
        double measured = Math.max(-MAX_TURN_RATE, Math.min(motion.turnRate(), MAX_TURN_RATE));
        double turnRate = measured * measured * measured / (measured * measured + WOBBLE * WOBBLE);
        double angle = Math.atan2(motion.velocityZ(), motion.velocityX()) + turnRate * DELAY_SECONDS;
        return new Route(motion.speed(), angle, turnRate);
    }

    /** The direction after that many blocks. */
    double angleAfter(double blocks) {
        double seconds = blocks / speed;
        return angle + turnRate * STRAIGHTENS_AFTER_SECONDS * (1 - Math.exp(-seconds / STRAIGHTENS_AFTER_SECONDS));
    }
}
