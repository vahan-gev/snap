package com.snap.objects;

import java.util.*;

public class Tree extends SnapObject{
    private List<TreeEntry> entries;

    public Tree() {
        this.entries = new ArrayList<>();
    }

    public Tree(List<TreeEntry> entries) {
        this.entries = new ArrayList<>(entries);
        Collections.sort(this.entries);
    }

    @Override
    public String getType() {
        return "tree";
    }

    @Override
    public byte[] serialize() {
        StringBuilder sb = new StringBuilder();

        Collections.sort(entries);

        for(TreeEntry entry : entries) {
            sb.append(entry.serialize()).append("\n");
        }

        return sb.toString().getBytes();
    }

    public void addEntry(TreeEntry entry) {
        entries.add(entry);
        Collections.sort(entries);
    }

    public void addFile(String hash, String name) {
        addEntry(TreeEntry.file(hash, name));
    }

    public void addDirectory(String hash, String name) {
        addEntry(TreeEntry.directory(hash, name));
    }

    public List<TreeEntry> getEntries() {
        return Collections.unmodifiableList(entries);
    }

    public TreeEntry findEntry(String name) {
        for(TreeEntry entry : entries) {
            if(entry.getName().equals(name)) {
                return entry;
            }
        }
        return null;
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        for(TreeEntry entry : entries) {
            sb.append(entry.toString()).append("\n");
        }
        return sb.toString();
    }
}
