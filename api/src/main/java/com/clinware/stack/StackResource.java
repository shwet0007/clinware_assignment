package com.clinware.stack;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

@ApplicationScoped
@Path("/api/stack")
@Produces(MediaType.APPLICATION_JSON)
public class StackResource {
    private final MinStack stack = new MinStack();
    private final ObjectMapper mapper;

    public StackResource(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    public record Value(String value) {}
    public record PopResult(String popped, StackState state) {}
    public record Failure(String error, String message) {}

    @GET
    public StackState state() {
        return StackState.of(stack);
    }

    @POST
    @Path("/push")
    public Response push(byte[] body) {
        Long value = PushRequest.parse(mapper, body);
        if (value == null) {
            return Response.status(400).entity(new Failure("INVALID_VALUE",
                    "Enter a valid signed 64-bit integer")).build();
        }
        // Hold the stack monitor through the mutation and its independent snapshot.
        synchronized (stack) {
            stack.push(value);
            return Response.ok(state()).build();
        }
    }

    @POST
    @Path("/pop")
    public Response pop() {
        synchronized (stack) {
            if (stack.isEmpty()) return empty("pop");
            String popped = Long.toString(stack.pop());
            return Response.ok(new PopResult(popped, state())).build();
        }
    }

    @GET
    @Path("/peek")
    public Response peek() {
        synchronized (stack) {
            if (stack.isEmpty()) return empty("peek");
            return Response.ok(new Value(Long.toString(stack.peek()))).build();
        }
    }

    @GET
    @Path("/min")
    public Response min() {
        synchronized (stack) {
            if (stack.isEmpty()) return empty("find the minimum");
            return Response.ok(new Value(Long.toString(stack.min()))).build();
        }
    }

    @DELETE
    public StackState clear() {
        synchronized (stack) {
            stack.clear();
            return state();
        }
    }

    private Response empty(String action) {
        return Response.status(409).entity(new Failure("STACK_EMPTY",
                "Cannot " + action + ": the stack is empty")).build();
    }
}
