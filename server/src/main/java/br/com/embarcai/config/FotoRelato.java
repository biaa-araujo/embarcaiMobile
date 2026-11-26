package br.com.embarcai.config;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class FotoRelato {
    private final Path pasta;

    public FotoRelato(@Value("${app.fotos-dir:${user.dir}/uploads/relatos}") String dir) {
        this.pasta = Path.of(dir).toAbsolutePath().normalize();
    }

    public void salvar(long id, String tipo, byte[] bytes) throws IOException {
        Files.createDirectories(pasta);
        Path destino = arquivo(id, tipo);
        if (!destino.startsWith(pasta)) {
            throw new IOException("caminho inválido");
        }
        Files.write(destino, bytes);
    }

    public byte[] ler(long id, String tipo) throws IOException {
        Path arquivo = arquivo(id, tipo);
        if (!arquivo.startsWith(pasta) || !Files.isRegularFile(arquivo)) return null;
        return Files.readAllBytes(arquivo);
    }

    private Path arquivo(long id, String tipo) {
        String extensao = "image/png".equals(tipo) ? ".png" : ".jpg";
        return pasta.resolve(id + extensao).normalize();
    }
}
