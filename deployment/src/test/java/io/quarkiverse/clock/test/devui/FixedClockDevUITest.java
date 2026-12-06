package io.quarkiverse.clock.test.devui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.jboss.shrinkwrap.api.ShrinkWrap;
import org.jboss.shrinkwrap.api.asset.StringAsset;
import org.jboss.shrinkwrap.api.spec.JavaArchive;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import io.quarkus.devui.tests.DevUIJsonRPCTest;
import io.quarkus.test.QuarkusDevModeTest;
import tools.jackson.databind.JsonNode;

public class FixedClockDevUITest extends DevUIJsonRPCTest {

    @RegisterExtension
    static final QuarkusDevModeTest config = new QuarkusDevModeTest()
            .setArchiveProducer(() -> ShrinkWrap.create(JavaArchive.class)
                    .addAsResource(new StringAsset("quarkus.clock.type=fixed\n"
                            + "quarkus.clock.fixed-instant=2000-01-01T00:00:00Z\n"), "application.properties"));

    public FixedClockDevUITest() {
        super("quarkus-clock");
    }

    @Test
    public void stateDescribesFixedClock() throws Exception {
        assertEquals("Fixed", executeJsonRPCMethod(String.class, "getTypeLabel"));

        JsonNode state = executeJsonRPCMethod("getState");
        assertEquals("fixed", state.get("type").asString());
        assertEquals("2000-01-01T00:00:00Z", state.get("instant").asString());
        assertEquals("2000-01-01T00:00:00Z", state.get("fixedInstant").asString());
        assertFalse(state.get("adjustable").asBoolean());
        assertTrue(state.get("differenceSeconds").asLong() < 0);
    }
}
