package io.quarkiverse.clock.devui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import io.quarkiverse.clock.AdjustableClock;
import io.quarkiverse.clock.ClockType;

class ClockJsonRpcServiceTest {

    private static ClockJsonRpcService service(Clock clock, ClockType type, String fixedInstant) {
        ClockJsonRpcService service = new ClockJsonRpcService();
        service.clock = clock;
        service.type = type;
        service.fixedInstant = Optional.ofNullable(fixedInstant);
        return service;
    }

    private static ClockJsonRpcService adjustable(String instant) {
        return service(new AdjustableClock(Instant.parse(instant), ZoneOffset.UTC), ClockType.ADJUSTABLE, null);
    }

    @Test
    void forwardAcceptsNegativeDurations() {
        ClockJsonRpcService service = adjustable("2027-01-01T00:00:00Z");
        assertEquals("2026-12-31T23:00:00Z", service.forward("-PT1H").instant());
        assertEquals("2027-01-03T23:00:00Z", service.forward(" P3D ").instant());
    }

    @Test
    void invalidDurationKeepsTheClock() {
        ClockJsonRpcService service = adjustable("2027-01-01T00:00:00Z");
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> service.forward("90 minutes"));
        assertEquals("'90 minutes' is not an ISO-8601 duration. Use e.g. PT90M, PT2H, P3D, or -PT1H.", e.getMessage());
        assertEquals("2027-01-01T00:00:00Z", service.getState().instant());
    }

    @Test
    void invalidInstantKeepsTheClock() {
        ClockJsonRpcService service = adjustable("2027-01-01T00:00:00Z");
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> service.travelTo("tomorrow"));
        assertEquals("'tomorrow' is not an ISO-8601 instant. Use e.g. 2027-01-01T00:00:00Z.", e.getMessage());
        assertThrows(IllegalArgumentException.class, () -> service.travelTo(null));
        assertEquals("2027-01-01T00:00:00Z", service.getState().instant());
    }

    @Test
    void forwardPastInstantMaxIsRejected() {
        ClockJsonRpcService service = adjustable("+1000000000-12-31T23:00:00Z");
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> service.forward("P1D"));
        assertEquals("Moving by P1D goes past the supported range of Instant.", e.getMessage());
        assertEquals("+1000000000-12-31T23:00:00Z", service.getState().instant());
    }

    @Test
    void fixedClockIsReadOnly() {
        ClockJsonRpcService service = service(Clock.fixed(Instant.parse("2000-01-01T00:00:00Z"), ZoneOffset.UTC),
                ClockType.FIXED, "2000-01-01T00:00:00Z");
        IllegalStateException e = assertThrows(IllegalStateException.class, () -> service.forward("PT1H"));
        assertEquals("The fixed clock is read-only. Set quarkus.clock.type=adjustable to change it.", e.getMessage());
        assertThrows(IllegalStateException.class, () -> service.travelTo("2027-01-01T00:00:00Z"));
        assertThrows(IllegalStateException.class, service::reset);

        ClockJsonRpcService.ClockState state = service.getState();
        assertEquals("fixed", state.type());
        assertEquals("Fixed", service.getTypeLabel());
        assertFalse(state.adjustable());
        assertEquals("2000-01-01T00:00:00Z", state.fixedInstant());
    }

    @Test
    void systemClockState() {
        ClockJsonRpcService service = service(Clock.systemUTC(), ClockType.SYSTEM, "2000-01-01T00:00:00Z");
        ClockJsonRpcService.ClockState state = service.getState();
        assertEquals("system", state.type());
        assertEquals("System", service.getTypeLabel());
        assertEquals("UTC", state.zone());
        assertFalse(state.adjustable());
        assertNull(state.fixedInstant());
        assertTrue(Math.abs(state.differenceSeconds()) <= 1);
    }

    @Test
    void systemDefaultZoneClockState() {
        ClockJsonRpcService service = service(Clock.systemDefaultZone(), ClockType.SYSTEM_DEFAULT_ZONE, null);
        ClockJsonRpcService.ClockState state = service.getState();
        ZoneId zone = Clock.systemDefaultZone().getZone();
        assertEquals("system-default-zone", state.type());
        assertEquals("System default zone", service.getTypeLabel());
        assertEquals(ZoneOffset.UTC.equals(zone.normalized()) ? "UTC" : zone.getId(), state.zone());
        assertFalse(state.adjustable());
        assertNull(state.fixedInstant());
        assertTrue(Math.abs(state.differenceSeconds()) <= 1);

        IllegalStateException e = assertThrows(IllegalStateException.class, () -> service.forward("PT1H"));
        assertEquals("The system-default-zone clock is read-only. Set quarkus.clock.type=adjustable to change it.",
                e.getMessage());
    }

    @Test
    void differenceIsRoundedTowardZero() {
        ClockJsonRpcService service = adjustable("2000-01-01T00:00:00Z");
        assertTrue(service.getState().differenceSeconds() < -800_000_000L);
        service.travelTo(Instant.now().plusSeconds(3 * 86400 + 4 * 3600).toString());
        long difference = service.getState().differenceSeconds();
        assertTrue(difference > 3 * 86400 + 4 * 3600 - 2 && difference <= 3 * 86400 + 4 * 3600, "got " + difference);
    }
}
