package com.clinware.stack;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.regex.Pattern;

final class PushRequest {
    private static final Pattern INTEGER = Pattern.compile("0|-?[1-9][0-9]*");

    // Read the original token type before Jackson can coerce numbers to strings.
    static Long parse(ObjectMapper mapper, String body) {
        if (body == null) return null;
        try {
            JsonNode root = mapper.reader()
                    .with(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
                    .with(DeserializationFeature.FAIL_ON_READING_DUP_TREE_KEY)
                    .readTree(body);
            if (root == null || !root.isObject()) return null;
            String value = root.path("value").textValue();
            if (value == null || value.length() > 20 || !INTEGER.matcher(value).matches()) return null;
            return Long.parseLong(value);
        } catch (JsonProcessingException | NumberFormatException invalid) {
            return null;
        }
    }
}
