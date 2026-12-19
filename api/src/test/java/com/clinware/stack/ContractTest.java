package com.clinware.stack;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.response.Response;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.*;
import java.util.function.IntFunction;
import java.util.stream.IntStream;

import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.*;

@QuarkusTest
class ContractTest {
    private static final String BASE = "/api/stack";
    private static final ObjectMapper JSON = new ObjectMapper();

    private JsonNode read(Response response, int status) {
        response.then().statusCode(status).contentType("application/json");
        return response.as(JsonNode.class);
    }

    private JsonNode check(JsonNode state) {
        JsonNode items = state.required("items");
        assertTrue(items.isArray());
        assertEquals(4, state.size());
        assertTrue(state.required("size").isInt());
        assertEquals(items.size(), state.get("size").intValue());
        long minimum = Long.MAX_VALUE;
        for (JsonNode item : items) {
            assertTrue(item.isTextual());
            minimum = Math.min(minimum, Long.parseLong(item.textValue()));
        }
        if (items.isEmpty()) {
            assertTrue(state.required("top").isNull());
            assertTrue(state.required("min").isNull());
        } else {
            assertEquals(items.get(items.size() - 1), state.required("top"));
            assertEquals(Long.toString(minimum), state.required("min").textValue());
        }
        return state;
    }

    @BeforeEach
    void clear() {
        assertEquals(0, check(read(given().delete(BASE), 200)).get("size").intValue());
    }

    private JsonNode state() {
        return check(read(given().get(BASE), 200));
    }

    private Response submit(String body) {
        return given().contentType("application/json; charset=UTF-8").body(body).post(BASE + "/push");
    }

    private JsonNode push(String value) {
        JsonNode result = check(read(submit(JSON.createObjectNode().put("value", value).toString()), 200));
        assertEquals(value, result.get("top").textValue());
        return result;
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "1", "-1", "42", "-42", "1000000", "-1000000", "2147483647",
            "2147483648", "-2147483648", "-2147483649", "9007199254740991", "9007199254740992",
            "9007199254740993", "-9007199254740993", "9223372036854775806", "9223372036854775807",
            "-9223372036854775807", "-9223372036854775808"})
    void roundTrip(String value) {
        assertEquals(push(value), state());
        assertEquals(value, read(given().get(BASE + "/peek"), 200).required("value").textValue());
        assertEquals(value, read(given().get(BASE + "/min"), 200).required("value").textValue());
        JsonNode pop = read(given().post(BASE + "/pop"), 200);
        assertEquals(value, pop.required("popped").textValue());
        assertEquals(state(), check(pop.required("state")));
        assertTrue(state().get("items").isEmpty());
    }

    private void invalid(String body) {
        JsonNode before = state();
        Response response = body == null ? given().post(BASE + "/push") : submit(body);
        JsonNode error = read(response, 400);
        assertEquals("INVALID_VALUE", error.required("error").textValue());
        assertEquals("Enter a valid signed 64-bit integer", error.required("message").textValue());
        assertEquals(before, state());
    }

    @Test
    void invalidValuesNeverMutate() {
        push("7");
        for (String value : new String[]{"", " ", "  ", "+", "-", "+0", "-0", "00", "01", "001",
                "-00", "-01", "+1", "+42", " 42", "42 ", " 42 ", "1.0", "0.0", "-1.5", ".5",
                "1.", "1e3", "1E3", "-1e5", "NaN", "Infinity", "-Infinity", "null", "undefined",
                "true", "false", "abc", "12abc", "abc12", "1 2", "1_000", "1,000", "0x10",
                "--1", "++1", "+-1", "-+1", "9223372036854775808", "-9223372036854775809",
                "9".repeat(35), "9".repeat(10000), "\t1", "1\t", "1\n", "\n1", "1\n2", "١", "１２"}) {
            invalid(JSON.createObjectNode().put("value", value).toString());
        }
    }

    @Test
    void invalidBodiesNeverMutate() {
        push("-3");
        for (String body : new String[]{null, "", " ", "{", "null", "{}", "{\"other\":\"42\"}",
                "[]", "\"42\"", "42", "true", "{\"value\":\"1\"}{}", "{\"value\":2,\"value\":\"3\"}"}) {
            invalid(body);
        }
        for (String token : List.of("null", "42", "0", "-1", "1.5", "true", "false", "[]", "{}", "[\"42\"]")) {
            invalid("{\"value\":" + token + "}");
        }
    }

    @Test
    void malformedUtf8CannotBeReplacedSilently() {
        JsonNode before = push("7");
        byte[] body = "{\"value\":\"42\",\"other\":\"x\"}".getBytes(StandardCharsets.UTF_8);
        body[body.length - 3] = (byte) 0xff;
        Response response = given().contentType("application/json").body(body).post(BASE + "/push");
        assertEquals("INVALID_VALUE", read(response, 400).required("error").textValue());
        assertEquals(before, state());

        // Valid Unicode in an unrelated field must still be accepted.
        assertEquals("42", read(submit("{\"value\":\"42\",\"other\":\"✓\"}"), 200).get("top").textValue());
    }

    @Test
    void mixedSequence() {
        clear();
        push("5");
        push("2");
        push("2");
        push("8");
        assertEquals("[\"5\",\"2\",\"2\",\"8\"]", state().get("items").toString());
        for (String expected : List.of("2", "2", "5")) {
            JsonNode result = read(given().post(BASE + "/pop"), 200);
            assertEquals(expected, check(result.get("state")).get("min").textValue());
            assertEquals(state(), result.get("state"));
        }
        clear();
        assertEquals("9", read(submit("{\"value\":\"9\",\"extra\":true}"), 200).get("top").textValue());
    }

    private List<JsonNode> simultaneous(int count, IntFunction<JsonNode> action) throws Exception {
        var pool = Executors.newFixedThreadPool(count);
        var start = new CyclicBarrier(count);
        try {
            List<Callable<JsonNode>> tasks = IntStream.range(0, count).mapToObj(i ->
                    (Callable<JsonNode>) () -> {
                        start.await(10, TimeUnit.SECONDS);
                        return action.apply(i);
                    }).toList();
            var results = new java.util.ArrayList<JsonNode>();
            for (var future : pool.invokeAll(tasks, 30, TimeUnit.SECONDS)) results.add(future.get());
            return results;
        } finally {
            pool.shutdownNow();
            assertTrue(pool.awaitTermination(10, TimeUnit.SECONDS));
        }
    }

    @Test
    void concurrentPush() throws Exception {
        Set<Integer> sizes = new HashSet<>();
        for (JsonNode result : simultaneous(20, i -> push(Integer.toString(i)))) {
            assertTrue(sizes.add(result.get("size").intValue()));
        }
        JsonNode items = state().get("items");
        assertEquals(20, items.size());
        for (int i = 0; i < 20; i++) {
            assertTrue(sizes.contains(i + 1));
            assertTrue(items.toString().contains("\"" + i + "\""));
        }
    }

    private JsonNode popOrConflict(int ignored) {
        Response response = given().post(BASE + "/pop");
        if (response.statusCode() == 409) return conflict(response);
        JsonNode result = read(response, 200);
        check(result.required("state"));
        assertTrue(result.required("popped").isTextual());
        return result;
    }

    private JsonNode conflict(Response response) {
        JsonNode error = read(response, 409);
        assertEquals("STACK_EMPTY", error.required("error").textValue());
        assertFalse(error.required("message").asText().isBlank());
        return error;
    }

    @ParameterizedTest
    @ValueSource(ints = {10, 30})
    void concurrentPop(int requests) throws Exception {
        for (int i = 0; i < 10; i++) push(Integer.toString(i));
        Set<String> popped = new HashSet<>();
        for (JsonNode result : simultaneous(requests, this::popOrConflict)) {
            if (result.has("popped")) {
                String value = result.get("popped").textValue();
                assertEquals(Integer.toString(result.get("state").get("size").intValue()), value);
                assertTrue(popped.add(value));
            }
        }
        assertEquals(10, popped.size());
        assertTrue(state().get("items").isEmpty());
    }

    @Test
    void mixedTraffic() throws Exception {
        var results = simultaneous(30, i -> switch (i % 3) {
            case 0 -> push(Integer.toString(i));
            case 1 -> popOrConflict(i);
            default -> state();
        });
        Set<String> values = new HashSet<>();
        for (JsonNode result : results) {
            if (result.has("popped")) assertTrue(values.add(result.get("popped").textValue()));
        }
        for (JsonNode item : state().get("items")) assertTrue(values.add(item.textValue()));
        assertEquals(10, values.size());
        for (int i = 0; i < 30; i += 3) assertTrue(values.contains(Integer.toString(i)));
    }

    @Test
    void concurrentEmptyOperations() throws Exception {
        simultaneous(15, i -> conflict(switch (i % 3) {
            case 0 -> given().get(BASE + "/min");
            case 1 -> given().get(BASE + "/peek");
            default -> given().post(BASE + "/pop");
        }));
        assertTrue(state().get("items").isEmpty());
    }
}
