package com.clinware.stack;

import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import org.jboss.logging.Logger;

import java.util.Map;

/** Converts uncaught exceptions into the JSON error shape described in the README. */
@Provider
public class GlobalExceptionMapper implements ExceptionMapper<Exception> {

    private static final Logger LOG = Logger.getLogger(GlobalExceptionMapper.class);

    @Override
    public Response toResponse(Exception e) {
        if (e instanceof jakarta.ws.rs.ClientErrorException client) {
            return client.getResponse();
        }
        LOG.error("Request failed", e);
        return Response.serverError()
                .type(MediaType.APPLICATION_JSON)
                .entity(Map.of("error", "INTERNAL_ERROR", "message", "Something went wrong"))
                .build();
    }
}
