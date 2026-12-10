package io;

import model.Election;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Сохранение/загрузка Election в/из файла. */
public final class ElectionIO {

    private final ElectionJsonCodec codec;

    public ElectionIO() {
        this(new ElectionJsonCodec());
    }

    public ElectionIO(ElectionJsonCodec codec) {
        if (codec == null) throw new IllegalArgumentException("codec is null");
        this.codec = codec;
    }

    public void save(Election election, Path path) throws IOException {
        if (election == null) throw new IllegalArgumentException("election is null");
        if (path == null) throw new IllegalArgumentException("path is null");
        String json = codec.toJson(election);
        Files.writeString(path, json);
    }

    public Election load(Path path) throws IOException {
        if (path == null) throw new IllegalArgumentException("path is null");
        String json = Files.readString(path);
        return codec.fromJson(json);
    }
}