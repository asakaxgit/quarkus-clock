package io.quarkiverse.clock.test;

import java.time.Clock;
import java.time.ZoneId;

import jakarta.inject.Inject;

import org.jboss.shrinkwrap.api.ShrinkWrap;
import org.jboss.shrinkwrap.api.spec.JavaArchive;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import io.quarkus.test.QuarkusExtensionTest;

public class ZonedDefaultClockTest {

    @RegisterExtension
    static final QuarkusExtensionTest unitTest = new QuarkusExtensionTest()
            .setArchiveProducer(() -> ShrinkWrap.create(JavaArchive.class))
            .overrideConfigKey("quarkus.clock.type", "zoned");

    @Inject
    Clock clock;

    @Test
    public void testZonedClockDefaultsToSystemDefaultZone() {
        Assertions.assertEquals(ZoneId.systemDefault(), clock.getZone());
    }
}
