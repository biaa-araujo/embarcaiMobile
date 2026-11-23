package br.com.embarcai.util;

import static org.junit.Assert.assertEquals;

import java.time.OffsetDateTime;
import org.junit.Test;

public class TempoTest {
    @Test
    public void recenteContaComoAgora() {
        assertEquals("agora", Tempo.atras(OffsetDateTime.now().toString()));
    }

    @Test
    public void umMinutoAtras() {
        assertEquals("há 1 min", Tempo.atras(OffsetDateTime.now().minusSeconds(90).toString()));
    }

    @Test
    public void duasHorasAtras() {
        assertEquals("há 2 h", Tempo.atras(OffsetDateTime.now().minusHours(2).toString()));
    }

    @Test
    public void textoInvalidoViraAgora() {
        assertEquals("agora", Tempo.atras("ontem"));
    }
}
