package com.snap.objects;

public class TreeEntry implements Comparable<TreeEntry> {
    private String mode;
    private String name;
    private String hash;
    private String type;

    public TreeEntry(String mode, String type, String hash, String name) {
        this.mode = mode;
        this.type = type;
        this.hash = hash;
        this.name = name;
    }

    public static TreeEntry file(String hash, String name) {
        return new TreeEntry("100644", "blob", hash, name);
    }

    public static TreeEntry directory(String hash, String name) {
        return new TreeEntry("040000", "tree", hash, name);
    }

    public String getMode() {
        return mode;
    }

    public String getName() {
        return name;
    }

    public String getHash() {
        return hash;
    }

    public String getType() {
        return type;
    }

    public boolean isTree() {
        return "tree".equals(type) || mode.startsWith("040");
    }

    public String serialize() {
        return mode + " " + name + "\0" + hash;
    }

    @Override
    public int compareTo(TreeEntry other) {
        String thisName = isTree() ? name + "/" : name;
        String otherName = other.isTree() ? other.name + "/" : other.name;
        return thisName.compareTo(otherName);
    }

    @Override
    public String toString() {
        return String.format("%s %s %s    %s", mode, type, hash, name);
    }
}
