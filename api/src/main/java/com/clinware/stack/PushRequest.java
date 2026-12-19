package com.clinware.stack;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;

final class PushRequest {
    private static final Pattern INTEGER = Pattern.compile("0|-?[1-9][0-9]*");

    // Read the original token type before Jackson can coerce numbers to strings.
    static Long parse(ObjectMapper mapper, byte[] body) {
        if (body == null) return null;
        try {
            // A REST String parameter silently replaces malformed UTF-8 before validation.
            String json = StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(body)).toString();
            JsonNode root = mapper.reader()
                    .with(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
                    .with(DeserializationFeature.FAIL_ON_READING_DUP_TREE_KEY)
                    .readTree(json);
            if (root == null || !root.isObject()) return null;
            String value = root.path("value").textValue();
            if (value == null || value.length() > 20 || !INTEGER.matcher(value).matches()) return null;
            return Long.parseLong(value);
        } catch (CharacterCodingException | JsonProcessingException | NumberFormatException invalid) {
            return null;
        }
    }
}
