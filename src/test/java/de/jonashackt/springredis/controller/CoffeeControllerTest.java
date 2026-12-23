package de.jonashackt.springredis.controller;

import de.jonashackt.springredis.CoffeeApplication;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import org.springframework.web.reactive.function.client.WebClient;
import org.testcontainers.containers.ComposeContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import reactor.core.publisher.Mono;

import java.io.File;

import static io.restassured.RestAssured.when;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsString;

@Testcontainers
@SpringBootTest(
        classes = CoffeeApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public class CoffeeControllerTest {

    @LocalServerPort
    private int port;

    @Container
    static ComposeContainer services =
            new ComposeContainer(new File("docker-compose.yml"))
                    .withExposedService("redis", 6379, Wait.forListeningPort());


    @Test
    public void are_coffees_added_to_redis() {

        when()
            .get("http://localhost:" + port + "/coffees")
        .then()
            .statusCode(HttpStatus.OK.value())
            .assertThat()
                .body(containsString("Black Alert Redis"))
                .body(containsString("Darth Redis"))
                .body(containsString("Jet Black Redis"));
    }

    @Disabled
    @Test
    public void does_app_send_and_receive_reactive_messages() {

        // When we send 3 different coffees
        when().post("http://localhost:" + port + "/message/coffee/fluffyVelour");
        when().post("http://localhost:" + port + "/message/coffee/groomySecret");
        when().post("http://localhost:" + port + "/message/coffee/marryMalone");

        WebClient client = WebClient.create("http://localhost:" + port);
        Mono<String> exchange = client.get().uri("/message/coffees")
                .exchangeToMono(res -> res.bodyToMono(String.class));

        // Given
        // Accessing http://localhost:8080/message/coffees with HTTP GET should trigger receiving messages
        String response = exchange.block();

        // Then we should receive everything
        assertThat(response, containsString("fluffyVelour"));
    }
}
