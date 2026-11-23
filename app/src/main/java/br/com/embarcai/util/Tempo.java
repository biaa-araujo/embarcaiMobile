package br.com.embarcai.util;

import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;

public final class Tempo {
    private Tempo() {}

    public static String atras(String iso) {
        if (iso == null || iso.trim().isEmpty()) return "agora";
        try {
            Instant instante = OffsetDateTime.parse(iso).toInstant();
            long segundos = Math.max(0, Duration.between(instante, Instant.now()).getSeconds());
            if (segundos < 45) return "agora";
            if (segundos < 3600) return "há " + (segundos / 60) + " min";
            if (segundos < 86400) return "há " + (segundos / 3600) + " h";
            return "há " + (segundos / 86400) + " d";
        } catch (DateTimeParseException e) {
            return "agora";
        }
    }
}
