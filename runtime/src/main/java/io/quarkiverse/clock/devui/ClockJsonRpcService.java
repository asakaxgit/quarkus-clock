package io.quarkiverse.clock.devui;

import java.time.Clock;
import java.time.DateTimeException;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Locale;
import java.util.Optional;

import jakarta.inject.Inject;

import org.eclipse.microprofile.config.inject.ConfigProperty;

import io.quarkiverse.clock.AdjustableClock;
import io.quarkiverse.clock.ClockType;
import io.quarkus.arc.ClientProxy;

/**
 * JSON-RPC backend of the Clock page in the Dev UI. Only registered in dev mode.
 */
public class ClockJsonRpcService {

    @Inject
    Clock clock;

    @ConfigProperty(name = "quarkus.clock.type", defaultValue = "system")
    ClockType type;

    @ConfigProperty(name = "quarkus.clock.fixed-instant")
    Optional<String> fixedInstant;

    public String getTypeLabel() {
        return label(type);
    }

    public ClockState getState() {
        Instant system = Instant.now();
        Instant current = clock.instant();
        return new ClockState(
                configName(type),
                label(type),
                zoneLabel(clock.getZone()),
                current.truncatedTo(ChronoUnit.MILLIS).toString(),
                system.truncatedTo(ChronoUnit.MILLIS).toString(),
                towardZeroSeconds(Duration.between(system, current)),
                adjustable().isPresent(),
                type == ClockType.FIXED ? fixedInstant.orElse(null) : null);
    }

    public ClockState forward(String duration) {
        Duration parsed = parseDuration(duration);
        AdjustableClock adjustable = requireAdjustable();
        try {
            adjustable.forward(parsed);
        } catch (DateTimeException | ArithmeticException e) {
            throw new IllegalArgumentException("Moving by " + duration.strip() + " goes past the supported range of Instant.",
                    e);
        }
        return getState();
    }

    public ClockState travelTo(String instant) {
        Instant parsed = parseInstant(instant);
        requireAdjustable().travelTo(parsed);
        return getState();
    }

    public ClockState reset() {
        requireAdjustable().reset();
        return getState();
    }

    private Optional<AdjustableClock> adjustable() {
        return ClientProxy.unwrap(clock) instanceof AdjustableClock adjustable ? Optional.of(adjustable) : Optional.empty();
    }

    private AdjustableClock requireAdjustable() {
        return adjustable().orElseThrow(() -> new IllegalStateException(
                "The " + configName(type) + " clock is read-only. Set quarkus.clock.type=adjustable to change it."));
    }

    private static Duration parseDuration(String value) {
        try {
            return Duration.parse(value == null ? "" : value.strip());
        } catch (DateTimeException e) {
            throw new IllegalArgumentException(
                    "'" + value + "' is not an ISO-8601 duration. Use e.g. PT90M, PT2H, P3D, or -PT1H.", e);
        }
    }

    private static Instant parseInstant(String value) {
        try {
            return Instant.parse(value == null ? "" : value.strip());
        } catch (DateTimeException e) {
            throw new IllegalArgumentException(
                    "'" + value + "' is not an ISO-8601 instant. Use e.g. 2027-01-01T00:00:00Z.", e);
        }
    }

    private static String zoneLabel(ZoneId zone) {
        return ZoneOffset.UTC.equals(zone.normalized()) ? "UTC" : zone.getId();
    }

    private static long towardZeroSeconds(Duration duration) {
        return duration.isNegative() ? -duration.negated().getSeconds() : duration.getSeconds();
    }

    private static String configName(ClockType type) {
        return type.name().toLowerCase(Locale.ROOT).replace('_', '-');
    }

    private static String label(ClockType type) {
        return switch (type) {
            case SYSTEM -> "System";
            case SYSTEM_DEFAULT_ZONE -> "System default zone";
            case FIXED -> "Fixed";
            case ADJUSTABLE -> "Adjustable";
        };
    }

    /**
     * Snapshot of the injected clock, sent to the Dev UI.
     *
     * @param type {@code system}, {@code system-default-zone}, {@code fixed} or {@code adjustable}
     * @param typeLabel display label of the type
     * @param zone zone of the clock; {@code UTC} for the UTC offset
     * @param instant {@code clock.instant()} as ISO-8601, millisecond precision
     * @param systemInstant {@code Instant.now()} as ISO-8601, millisecond precision
     * @param differenceSeconds whole seconds of {@code instant - systemInstant}, rounded toward zero
     * @param adjustable whether the clock can be changed from the Dev UI
     * @param fixedInstant the configured {@code quarkus.clock.fixed-instant} for the fixed clock, otherwise {@code null}
     */
    public record ClockState(
            String type,
            String typeLabel,
            String zone,
            String instant,
            String systemInstant,
            long differenceSeconds,
            boolean adjustable,
            String fixedInstant) {
    }
}
