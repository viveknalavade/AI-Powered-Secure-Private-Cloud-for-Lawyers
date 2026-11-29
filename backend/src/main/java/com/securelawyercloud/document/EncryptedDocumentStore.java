package com.securelawyercloud.document;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import java.nio.file.*;
import java.nio.ByteBuffer;
import java.io.IOException;
import java.util.Set;

@Component
public class EncryptedDocumentStore {
    private final Path root;
    public EncryptedDocumentStore(@Value("${app.documents.storage}") String configured) throws IOException {
        Path path=Path.of(configured).normalize();
        String normalized=path.toString().replace('\\','/').toLowerCase();
        if(!path.isAbsolute() || normalized.contains("/frontend") || normalized.contains("/src/main/resources") || normalized.contains("/target/"))
            throw new IllegalStateException("DOCUMENT_STORAGE_PATH must be an absolute private directory outside frontend and build resources.");
        Files.createDirectories(path);root=path.toRealPath();
    }
    private Path path(String name){
        if(!name.matches("[0-9a-f-]{36}\\.enc"))throw new SecurityException("Invalid storage identifier");
        return root.resolve(name);
    }
    public void write(String name,byte[] encrypted)throws IOException {
        boolean created=false;
        try(var channel=Files.newByteChannel(path(name),Set.of(StandardOpenOption.CREATE_NEW,StandardOpenOption.WRITE,LinkOption.NOFOLLOW_LINKS))){
            created=true;var buffer=ByteBuffer.wrap(encrypted);while(buffer.hasRemaining())channel.write(buffer);
        }catch(IOException e){if(created)Files.deleteIfExists(path(name));throw e;}
    }
    public byte[] read(String name,long size)throws IOException {
        if(size<17 || size>DocumentValidator.MAX_FILE+16)throw new IOException("Invalid encrypted size");
        try(var channel=Files.newByteChannel(path(name),Set.of(StandardOpenOption.READ,LinkOption.NOFOLLOW_LINKS))){
            if(channel.size()!=size)throw new IOException("Invalid encrypted size");
            var buffer=ByteBuffer.allocate((int)size);while(buffer.hasRemaining()){if(channel.read(buffer)<0)throw new IOException("Incomplete document");}
            return buffer.array();
        }
    }
    public void removeRollback(String name)throws IOException {Files.deleteIfExists(path(name));}
}
