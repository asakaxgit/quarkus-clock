package io.quarkiverse.clock.it;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.is;

import java.time.ZoneId;
import java.util.Map;

import org.junit.jupiter.api.Test;

import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.QuarkusTestProfile;
import io.quarkus.test.junit.TestProfile;

@QuarkusTest
@TestProfile(SystemDefaultZoneClockResourceTest.SystemDefaultZoneProfile.class)
public class SystemDefaultZoneClockResourceTest {

    public static class SystemDefaultZoneProfile implements QuarkusTestProfile {
        @Override
        public Map<String, String> getConfigOverrides() {
            return Map.of("quarkus.clock.type", "system-default-zone");
        }
    }

    @Test
    public void testZoneMatchesJvmDefault() {
        given()
                .when().get("/clock/zone")
                .then()
                .statusCode(200)
                .body(is(ZoneId.systemDefault().getId()));
    }
}
