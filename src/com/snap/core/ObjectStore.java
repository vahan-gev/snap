package com.snap.core;

import com.snap.objects.*;
import com.snap.util.*;
import java.io.*;
import java.nio.file.*;

public class ObjectStore {

    private Path objectsDir;

    public ObjectStore(Path snapDir) {
        this.objectsDir = snapDir.resolve("objects");
    }

    public String store(SnapObject obj) throws IOException {
        byte[] fullData = obj.getFullData();

        String hash = HashUtil.sha1(fullData);
        obj.setHash(hash);

        Path objectPath = getObjectPath(hash);

        if(!Files.exists(objectPath)) {
            byte[] compressed = FileUtil.compress(fullData);

            FileUtil.writeFile(objectPath, compressed);
        }

        return hash;
    }
    
    public void storeRaw(String hash, String type, byte[] content) throws IOException {
        Path objectPath = getObjectPath(hash);
        
        if(!Files.exists(objectPath)) {
            String header = type + " " + content.length;
            byte[] headerBytes = header.getBytes();
            byte[] fullData = new byte[headerBytes.length + 1 + content.length];
            System.arraycopy(headerBytes, 0, fullData, 0, headerBytes.length);
            fullData[headerBytes.length] = 0;
            System.arraycopy(content, 0, fullData, headerBytes.length + 1, content.length);
            
            byte[] compressed = FileUtil.compress(fullData);
            FileUtil.writeFile(objectPath, compressed);
        }
    }
    
    public SnapObject retrieve(String hash) throws IOException {
        Path objectPath = getObjectPath(hash);

        if(!Files.exists(objectPath)) {
            return null;
        }

        byte[] compressed = FileUtil.readFile(objectPath);
        byte[] data = FileUtil.decompress(compressed);

        return parseObject(data, hash);
    }

    public boolean exists(String hash) {
        return Files.exists(getObjectPath(hash));
    }

    private Path getObjectPath(String hash) {
        String dir = hash.substring(0, 2);
        String file = hash.substring(2);
        return objectsDir.resolve(dir).resolve(file);
    }

    private SnapObject parseObject(byte[] data, String hash) throws IOException {
        int nullIndex = -1;
        for(int i = 0; i < data.length; i++) {
            if(data[i] == 0) {
                nullIndex = i;
                break;
            }
        }

        if(nullIndex == -1) {
            throw new IOException("Invalid object: no null byte found");
        }

        String header = new String(data, 0, nullIndex);
        String[] parts = header.split(" ");
        String type = parts[0];

        byte[] content = new byte[data.length - nullIndex - 1];
        System.arraycopy(data, nullIndex + 1, content, 0, content.length);

        SnapObject obj;
        switch(type) {
            case "blob":
                obj = new Blob(content);
                break;
            case "tree":
                obj = parseTree(content);
                break;
            case "commit":
                obj = Commit.parse(new String(content));
                break;
            default:
                throw new IOException("Unknown object type: " + type);
        }

        obj.setHash(hash);
        return obj;
    }

    private Tree parseTree(byte[] content) {
        Tree tree = new Tree();
        String data = new String(content);
        String[] lines = data.split("\n");
        for(String line : lines) {
            if(line.isEmpty()) continue;

            int nullIndex = line.indexOf('\0');
            if(nullIndex == -1) continue;

            String modeAndName = line.substring(0, nullIndex);
            String entryHash = line.substring(nullIndex + 1);

            int spaceIndex = modeAndName.indexOf(' ');
            if(spaceIndex == -1) continue;

            String mode = modeAndName.substring(0, spaceIndex);
            String name = modeAndName.substring(spaceIndex + 1);
            String entryType = mode.startsWith("040") ? "tree" : "blob";

            tree.addEntry(new TreeEntry(mode, entryType, entryHash, name));
        }

        return tree;
    }
}
