package org.acme.context.prices;

import static java.util.concurrent.TimeUnit.SECONDS;
import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import jakarta.ws.rs.client.Client;
import jakarta.ws.rs.client.ClientBuilder;
import jakarta.ws.rs.client.WebTarget;
import jakarta.ws.rs.sse.SseEventSource;

import org.acme.context.Price;
import org.junit.jupiter.api.Test;

import io.quarkus.test.common.WithTestResource;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.RestAssured;
import io.restassured.common.mapper.TypeRef;

@QuarkusTest
public class PriceTest {

    private static final String PRICES_SSE_ENDPOINT = "http://localhost:8081/prices";

    @Test
    public void test() {
        // Check we don't have any prices
        List<Price> pricesStart = RestAssured.get("/prices/all").as(new TypeRef<>() {});
        assertTrue(pricesStart.isEmpty());

        // Stream the prices
        Client client = ClientBuilder.newClient();
        WebTarget target = client.target(PRICES_SSE_ENDPOINT);
        List<Double> received = new CopyOnWriteArrayList<>();
        SseEventSource source = SseEventSource.target(target).build();
        source.register(inboundSseEvent -> received.add(Double.valueOf(inboundSseEvent.readData())));
        source.open();

        // Send the prices
        Price p1 = new Price();
        p1.value = 1.0;
        Price p2 = new Price();
        p2.value = 4.0;
        Price p3 = new Price();
        p3.value = 2.0;
        RestAssured.given().header("Content-Type", "application/json").body(p1).post("/").then().statusCode(204);
        RestAssured.given().header("Content-Type", "application/json").body(p2).post("/").then().statusCode(204);
        RestAssured.given().header("Content-Type", "application/json").body(p3).post("/").then().statusCode(204);

        await().atMost(10, SECONDS).untilAsserted(() -> {
            assertEquals(3, received.size());
        });
        source.close();

        assertTrue(received.contains(p1.value));
        assertTrue(received.contains(p2.value));
        assertTrue(received.contains(p3.value));

        await().atMost(10, SECONDS).untilAsserted(() -> {
            List<Price> pricesEnd = RestAssured.get("/prices/all").as(new TypeRef<>() {});
            assertEquals(3, pricesEnd.size());
        });
    }

}
