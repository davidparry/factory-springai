package com.davidparry.factory.adapter.obsidian.fixture;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** A module class that writes a note itself, without the vault's temporary file, atomic move and lock. */
public final class WritesBesideTheVault {

    public void write(Path note, String text) throws IOException {
        Files.writeString(note, text);
    }
}
