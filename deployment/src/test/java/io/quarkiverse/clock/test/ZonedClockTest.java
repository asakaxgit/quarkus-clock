package io.quarkiverse.clock.test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

import jakarta.inject.Inject;

import org.jboss.shrinkwrap.api.ShrinkWrap;
import org.jboss.shrinkwrap.api.spec.JavaArchive;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import io.quarkus.test.QuarkusExtensionTest;

public class ZonedClockTest {

    @RegisterExtension
    static final QuarkusExtensionTest unitTest = new QuarkusExtensionTest()
            .setArchiveProducer(() -> ShrinkWrap.create(JavaArchive.class))
            .overrideConfigKey("quarkus.clock.type", "zoned")
            .overrideConfigKey("quarkus.clock.time-zone", "Asia/Tokyo");

    @Inject
    Clock clock;

    @Test
    public void testZonedClockUsesConfiguredTimeZone() {
        Assertions.assertEquals(ZoneId.of("Asia/Tokyo"), clock.getZone());
        Assertions.assertTrue(Math.abs(Instant.now().toEpochMilli() - clock.millis()) < 1000);
    }
}
