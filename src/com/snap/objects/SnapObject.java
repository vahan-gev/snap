package com.snap.objects;

public abstract class SnapObject {
    protected String hash;

    public abstract String getType();

    public abstract byte[] serialize();

    public byte[] getFullData() {
        byte[] content = serialize();

        String header = getType() + " " + content.length + "\0";
        byte[] headerBytes = header.getBytes();

        byte[] fullData = new byte[headerBytes.length + content.length];

        System.arraycopy(headerBytes, 0, fullData, 0, headerBytes.length);

        System.arraycopy(content, 0, fullData, headerBytes.length, content.length);

        return fullData;
    }

    public String getHash() {
        return hash;
    }

    public void setHash(String hash) {
        this.hash = hash;
    }
}
