package io.quarkiverse.clock.test.devui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;

import org.jboss.shrinkwrap.api.ShrinkWrap;
import org.jboss.shrinkwrap.api.asset.StringAsset;
import org.jboss.shrinkwrap.api.spec.JavaArchive;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;

import io.quarkus.devui.tests.DevUIJsonRPCTest;
import io.quarkus.test.QuarkusDevModeTest;
import tools.jackson.databind.JsonNode;

public class AdjustableClockDevUITest extends DevUIJsonRPCTest {

    @RegisterExtension
    static final QuarkusDevModeTest config = new QuarkusDevModeTest()
            .setArchiveProducer(() -> ShrinkWrap.create(JavaArchive.class)
                    .addAsResource(new StringAsset("quarkus.clock.type=adjustable\n"), "application.properties"));

    public AdjustableClockDevUITest() {
        super("quarkus-clock");
    }

    @Test
    public void typeLabel() throws Exception {
        assertEquals("Adjustable", executeJsonRPCMethod(String.class, "getTypeLabel"));
    }

    @Test
    public void stateDescribesAdjustableClock() throws Exception {
        JsonNode state = executeJsonRPCMethod("reset");
        assertEquals("adjustable", state.get("type").asString());
        assertEquals("UTC", state.get("zone").asString());
        assertTrue(state.get("adjustable").asBoolean());
        assertTrue(state.path("fixedInstant").isMissingNode() || state.get("fixedInstant").isNull());
    }

    @Test
    public void forwardTravelAndReset() throws Exception {
        JsonNode travelled = executeJsonRPCMethod("travelTo", Map.of("instant", "2027-01-01T00:00:00Z"));
        assertEquals("2027-01-01T00:00:00Z", travelled.get("instant").asString());

        JsonNode forwarded = executeJsonRPCMethod("forward", Map.of("duration", "P1DT2H"));
        assertEquals("2027-01-02T02:00:00Z", forwarded.get("instant").asString());

        JsonNode back = executeJsonRPCMethod("forward", Map.of("duration", "-PT2H"));
        assertEquals("2027-01-02T00:00:00Z", back.get("instant").asString());
        assertEquals("2027-01-02T00:00:00Z", executeJsonRPCMethod("getState").get("instant").asString());

        JsonNode reset = executeJsonRPCMethod("reset");
        Instant now = Instant.parse(reset.get("instant").asString());
        assertTrue(Duration.between(now, Instant.now()).abs().toSeconds() < 5, "reset should return to system time: " + now);
        assertTrue(Math.abs(reset.get("differenceSeconds").asLong()) < 5);
    }
}
