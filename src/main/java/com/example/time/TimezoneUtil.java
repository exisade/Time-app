package com.example.time;

import java.util.regex.Pattern;

/**
 * Utility class for validating and parsing the {@code timezone} request parameter.
 *
 * <p>Accepted format is {@code UTC}, {@code UTC+N} or {@code UTC-N}, where {@code N}
 * is an integer number of hours in the inclusive range [0, 18] (the maximum
 * offset representable by {@link java.time.ZoneOffset}).</p>
 *
 * <p>Examples of valid values: {@code UTC}, {@code UTC+2}, {@code UTC-5}, {@code UTC+0}.</p>
 * <p>Examples of invalid values: {@code UTC+19}, {@code GMT+2}, {@code Europe/Paris}, {@code abc}.</p>
 */
public final class TimezoneUtil {

    /** Default timezone label used when no parameter and no cookie are present. */
    public static final String DEFAULT_TIMEZONE = "UTC";

    private static final Pattern TIMEZONE_PATTERN = Pattern.compile("^UTC(?<sign>[+-])?(?<hours>\\d{1,2})?$");

    private static final int MIN_OFFSET_HOURS = -18;
    private static final int MAX_OFFSET_HOURS = 18;

    private TimezoneUtil() {
        // Utility class, no instances.
    }

    /**
     * Validates a timezone string.
     *
     * @param timezone the raw value of the {@code timezone} request parameter (may be {@code null})
     * @return {@code true} if the value is a well-formed and in-range timezone label
     */
    public static boolean isValid(final String timezone) {
        if (timezone == null) {
            return false;
        }
        final String trimmed = timezone.trim();
        final var matcher = TIMEZONE_PATTERN.matcher(trimmed);
        if (!matcher.matches()) {
            return false;
        }
        final String hoursGroup = matcher.group("hours");
        final String signGroup = matcher.group("sign");

        // "UTC" alone is valid and equivalent to an offset of 0.
        if (hoursGroup == null) {
            return signGroup == null;
        }
        // A sign must be present if hours are specified (e.g. "UTC2" is not allowed).
        if (signGroup == null) {
            return false;
        }

        final int hours = Integer.parseInt(hoursGroup);
        final int signedHours = "-".equals(signGroup) ? -hours : hours;
        return signedHours >= MIN_OFFSET_HOURS && signedHours <= MAX_OFFSET_HOURS;
    }

    /**
     * Parses the number of offset hours from a timezone string.
     *
     * <p>The caller should have already validated the string with {@link #isValid(String)};
     * if the string is not valid, this method falls back to {@code 0} (UTC).</p>
     *
     * @param timezone the timezone label, e.g. {@code "UTC+2"}
     * @return the signed number of hours offset from UTC
     */
    public static int parseOffsetHours(final String timezone) {
        if (!isValid(timezone)) {
            return 0;
        }
        final var matcher = TIMEZONE_PATTERN.matcher(timezone.trim());
        if (!matcher.matches()) {
            return 0;
        }
        final String hoursGroup = matcher.group("hours");
        if (hoursGroup == null) {
            return 0;
        }
        final int hours = Integer.parseInt(hoursGroup);
        return "-".equals(matcher.group("sign")) ? -hours : hours;
    }

    /**
     * Builds a normalized display label such as {@code "UTC"}, {@code "UTC+2"} or {@code "UTC-5"}
     * from a signed offset in hours.
     *
     * @param offsetHours signed number of hours offset from UTC
     * @return the normalized label
     */
    public static String toLabel(final int offsetHours) {
        if (offsetHours == 0) {
            return "UTC";
        }
        return offsetHours > 0 ? "UTC+" + offsetHours : "UTC" + offsetHours;
    }
}
