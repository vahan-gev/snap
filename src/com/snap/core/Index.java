package com.snap.core;

import com.snap.util.*;
import java.io.*;
import java.nio.file.*;
import java.util.*;

public class Index {
    private Path indexPath;

    private TreeMap<String, IndexEntry> entries;

    public Index(Path snapDir) {
        this.indexPath = snapDir.resolve("index");
        this.entries = new TreeMap<>();
    }

    public void load() throws IOException {
        entries.clear();

        if(!Files.exists(indexPath)) {
            return;
        }

        String content = FileUtil.readFileAsString(indexPath);
        String[] lines = content.split("\n");

        for(String line : lines) {
            if(line.isEmpty()) continue;

            String[] parts = line.split(" ", 3);
            if(parts.length == 3) {
                String mode = parts[0];
                String hash = parts[1];
                String path = parts[2];
                entries.put(path, new IndexEntry(mode, hash, path));
            }
        }
    }

    public void save() throws IOException {
        StringBuilder sb = new StringBuilder();

        for(IndexEntry entry : entries.values()) {
            sb.append(entry.getMode()).append(" ");
            sb.append(entry.getHash()).append(" ");
            sb.append(entry.getPath()).append("\n");
        }

        FileUtil.writeFile(indexPath, sb.toString());
    }

    public void add(String path, String hash, String mode) {
        entries.put(path, new IndexEntry(mode, hash, path));
    }

    public void add(String path, String hash) {
        add(path, hash, "100644");
    }

    public void remove(String path) {
        entries.remove(path);
    }

    public IndexEntry get(String path) {
        return entries.get(path);
    }

    public Collection<IndexEntry> getEntries() {
        return entries.values();
    }

    public void clear() {
        entries.clear();
    }

    public boolean isEmpty() {
        return entries.isEmpty();
    }

    public Set<String> getPaths() {
        return entries.keySet();
    }

    public static class IndexEntry {
        private String mode;
        private String hash;
        private String path;

        public IndexEntry(String mode, String hash, String path) {
            this.mode = mode;
            this.hash = hash;
            this.path = path;
        }

        public String getMode() { return mode; }
        public String getHash() { return hash; }
        public String getPath() { return path; }

        @Override
        public String toString() {
            return String.format("%s %s %s", mode, hash, path);
        }
    }
}
