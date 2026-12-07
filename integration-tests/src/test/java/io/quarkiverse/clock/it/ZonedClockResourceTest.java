package io.quarkiverse.clock.it;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.is;

import java.util.Map;

import org.junit.jupiter.api.Test;

import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.QuarkusTestProfile;
import io.quarkus.test.junit.TestProfile;

@QuarkusTest
@TestProfile(ZonedClockResourceTest.ZonedProfile.class)
public class ZonedClockResourceTest {

    public static class ZonedProfile implements QuarkusTestProfile {
        @Override
        public Map<String, String> getConfigOverrides() {
            return Map.of("quarkus.clock.type", "zoned", "quarkus.clock.time-zone", "Asia/Tokyo");
        }
    }

    @Test
    public void testZoneMatchesConfiguredTimeZone() {
        given()
                .when().get("/clock/zone")
                .then()
                .statusCode(200)
                .body(is("Asia/Tokyo"));
    }
}
