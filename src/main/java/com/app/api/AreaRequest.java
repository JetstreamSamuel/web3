package com.app.api;

import com.app.model.Point;
import jakarta.json.Json;
import jakarta.json.stream.JsonParser;
import jakarta.json.stream.JsonParser.Event;

import java.io.ByteArrayInputStream;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;

record AreaRequest(Long versionId, List<Point> points) {
    static AreaRequest read(byte[] body) {
        try (var parser = Json.createParser(new InputStreamReader(new ByteArrayInputStream(body), StandardCharsets.UTF_8.newDecoder()))) {
            if (!parser.hasNext()) throw invalid();
            var event = parser.next();
            AreaRequest request = switch (event) {
                case START_ARRAY -> new AreaRequest(null, readPoints(parser));
                case START_OBJECT -> readObject(parser, false);
                default -> throw invalid();
            };
            if (parser.hasNext()) throw invalid();
            return request;
        }
    }

    private static AreaRequest readObject(JsonParser parser, boolean nested) {
        Long versionId = null;
        BigDecimal x = null;
        BigDecimal y = null;
        BigDecimal r = null;
        List<Point> points = null;
        var seen = new HashSet<String>();
        while (parser.hasNext()) {
            var event = parser.next();
            if (event == Event.END_OBJECT) {
                if (points != null) {
                    if (x != null || y != null || r != null) throw invalid();
                    return new AreaRequest(versionId, points);
                }
                if (x == null || y == null || r == null) {
                    throw new IllegalArgumentException("Для каждой точки укажите числовые x, y и r.");
                }
                return new AreaRequest(versionId, List.of(new Point(x.intValueExact(), y, r)));
            }
            if (event != Event.KEY_NAME) throw invalid();
            String key = parser.getString();
            if (!seen.add(key) || !parser.hasNext()) throw invalid();
            event = parser.next();
            switch (key) {
                case "x" -> x = number(parser, event);
                case "y" -> y = number(parser, event);
                case "r" -> r = number(parser, event);
                case "versionId" -> {
                    if (nested) throw invalid();
                    versionId = number(parser, event).longValueExact();
                    if (versionId < 1) throw invalid();
                }
                case "points" -> {
                    if (nested || event != Event.START_ARRAY) throw invalid();
                    points = readPoints(parser);
                }
                default -> throw invalid();
            }
        }
        throw invalid();
    }

    private static List<Point> readPoints(JsonParser parser) {
        var points = new ArrayList<Point>();
        while (parser.hasNext()) {
            var event = parser.next();
            if (event == Event.END_ARRAY) {
                if (points.isEmpty()) throw new IllegalArgumentException("Пакет точек пуст.");
                return List.copyOf(points);
            }
            if (event != Event.START_OBJECT) throw invalid();
            if (points.size() == 500) throw new IllegalArgumentException("Не более 500 точек в пакете.");
            points.add(readObject(parser, true).points().getFirst());
        }
        throw invalid();
    }

    private static BigDecimal number(JsonParser parser, Event event) {
        if (event != Event.VALUE_NUMBER) throw invalid();
        BigDecimal number = parser.getBigDecimal();
        if (number.precision() > 50 || number.scale() < -50 || number.scale() > 50) throw invalid();
        return number.stripTrailingZeros();
    }

    String fingerprint() {
        var canonical = new StringBuilder().append(versionId).append(':');
        for (Point point : points) {
            canonical.append(point.x()).append(',').append(point.y().toPlainString())
                    .append(',').append(point.r().toPlainString()).append(';');
        }
        try {
            var sha256 = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(sha256.digest(canonical.toString().getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static IllegalArgumentException invalid() {
        return new IllegalArgumentException("Ожидается объект точки {x,y,r} или массив точек.");
    }
}