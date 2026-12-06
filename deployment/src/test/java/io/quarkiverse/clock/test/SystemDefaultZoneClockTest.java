package io.quarkiverse.clock.test;

import java.time.Clock;
import java.time.ZoneId;
import java.time.ZoneOffset;

import jakarta.inject.Inject;

import org.jboss.shrinkwrap.api.ShrinkWrap;
import org.jboss.shrinkwrap.api.spec.JavaArchive;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import io.quarkus.test.QuarkusExtensionTest;

public class SystemDefaultZoneClockTest {

    @RegisterExtension
    static final QuarkusExtensionTest unitTest = new QuarkusExtensionTest()
            .setArchiveProducer(() -> ShrinkWrap.create(JavaArchive.class))
            .overrideConfigKey("quarkus.clock.type", "system-default-zone");

    @Inject
    Clock clock;

    @Test
    public void testSystemDefaultZoneClockUsesJvmDefaultZone() {
        Assertions.assertEquals(ZoneId.systemDefault(), clock.getZone());
        Assertions.assertEquals(Clock.systemDefaultZone().getZone(), clock.getZone());
        // Contrast with the default `system` type, which is UTC.
        Assertions.assertEquals(ZoneOffset.UTC, Clock.systemUTC().getZone());
    }
}
