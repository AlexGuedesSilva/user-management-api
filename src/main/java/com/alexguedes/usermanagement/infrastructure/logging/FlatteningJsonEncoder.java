package com.alexguedes.usermanagement.infrastructure.logging;

import java.util.List;

import org.slf4j.event.KeyValuePair;

import com.fasterxml.jackson.core.io.JsonStringEncoder;

import ch.qos.logback.classic.encoder.JsonEncoder;
import ch.qos.logback.classic.spi.ILoggingEvent;

public class FlatteningJsonEncoder extends JsonEncoder {

    @Override
    protected void appendKeyValuePairs(StringBuilder builder, ILoggingEvent event) {
        List<KeyValuePair> keyValuePairs = event.getKeyValuePairs();

        if (keyValuePairs == null || keyValuePairs.isEmpty()) {
            return;
        }

        builder.append(',');

        for (int index = 0; index < keyValuePairs.size(); index++) {
            if (index > 0) {
                builder.append(',');
            }

            KeyValuePair pair = keyValuePairs.get(index);
            appendTopLevelField(builder, pair.key, pair.value);
        }
    }

    private void appendTopLevelField(StringBuilder builder, String key, Object value) {
        builder.append('"')
                .append(escape(key))
                .append("\":");

        if (value == null) {
            builder.append("null");
            return;
        }

        if (value instanceof Number || value instanceof Boolean) {
            builder.append(value);
            return;
        }

        builder.append('"')
                .append(escape(String.valueOf(value)))
                .append('"');
    }

    private String escape(String value) {
        return new String(JsonStringEncoder.getInstance().quoteAsString(value));
    }
}
