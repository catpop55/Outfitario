package com.outfitario.integration.storage;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.FileSystemUtils;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Pattern;

/** Almacenamiento en una carpeta local (perfil dev). La carpeta está fuera del proyecto y de Git. */
@Component
public class LocalStorageService implements StorageService {

    /** Solo letras, números, guiones, puntos y barras: nada de "..", rutas absolutas ni caracteres raros. */
    private static final Pattern SAFE_KEY = Pattern.compile("^[a-zA-Z0-9][a-zA-Z0-9._/-]{0,250}$");

    private final Path root;

    public LocalStorageService(@Value("${outfitario.storage.local-dir}") String dir) {
        this.root = Path.of(dir).toAbsolutePath().normalize();
    }

    @Override
    public void put(String key, byte[] data, String mimeType) {
        Path target = resolve(key);
        try {
            Files.createDirectories(target.getParent());
            Files.write(target, data);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Override
    public byte[] get(String key) {
        try {
            return Files.readAllBytes(resolve(key));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Override
    public void delete(String key) {
        try {
            Files.deleteIfExists(resolve(key));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Override
    public void deletePrefix(String prefix) {
        try {
            FileSystemUtils.deleteRecursively(resolve(prefix));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Defensa frente a path traversal: la ruta final debe quedar siempre dentro de la carpeta raíz. */
    Path resolve(String key) {
        if (key == null || !SAFE_KEY.matcher(key).matches() || key.contains("..")) {
            throw new IllegalArgumentException("Clave de almacenamiento no válida");
        }
        Path p = root.resolve(key).normalize();
        if (!p.startsWith(root)) {
            throw new IllegalArgumentException("Clave de almacenamiento no válida");
        }
        return p;
    }
}
