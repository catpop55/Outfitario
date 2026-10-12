package com.outfitario.integration.storage;

/**
 * Puerto de almacenamiento de ficheros. En desarrollo se usa el disco local;
 * en producción, un almacenamiento S3 en la UE. Las claves las genera siempre el servidor.
 */
public interface StorageService {

    void put(String key, byte[] data, String mimeType);

    byte[] get(String key);

    void delete(String key);

    /** Borra todo lo que cuelga de un prefijo (p. ej. todas las imágenes de un usuario dado de baja). */
    void deletePrefix(String prefix);
}
