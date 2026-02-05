package com.snap.objects;

public class Blob extends SnapObject { 
    private byte[] content;


    public Blob(byte[] content) {
        this.content = content;
    }
    
    public Blob(String content) {
        this.content = content.getBytes();
    }

    @Override
    public String getType() {
        return "blob";
    }

    @Override
    public byte[] serialize() {
        return content;
    }

    public byte[] getContent() {
        return content;
    }

    public String getContentAsString() {
        return new String(content);
    }
}
