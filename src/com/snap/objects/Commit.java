package com.snap.objects;
import java.text.SimpleDateFormat;
import java.util.*;

public class Commit extends SnapObject {
    private String treeHash;
    private String parentHash;

    private String authorName;
    private String authorEmail;
    private Date timestamp;
    private String message;

    public Commit(String treeHash, String parentHash, String authorName, String authorEmail, String message) {
        this.treeHash = treeHash;
        this.parentHash = parentHash;
        this.authorName = authorName;
        this.authorEmail = authorEmail;
        this.timestamp = new Date();
        this.message = message;
    }

    @Override
    public String getType() {
        return "commit";
    }

    @Override
    public byte[] serialize() {
        StringBuilder sb = new StringBuilder();

        sb.append("tree ").append(treeHash).append("\n");

        if(parentHash != null && !parentHash.isEmpty()) {
            sb.append("parent ").append(parentHash).append("\n");
        }

        String timeStr = formatTimestamp(timestamp);
        sb.append("author ").append(authorName)
          .append(" <").append(authorEmail).append("> ")
          .append(timeStr).append("\n");
        sb.append("committer ").append(authorName)
          .append(" <").append(authorEmail).append("> ")
          .append(timeStr).append("\n");

        sb.append("\n");

        sb.append(message).append("\n");

        return sb.toString().getBytes();
    }

    private String formatTimestamp(Date date) {
        long unixTime = date.getTime() / 1000;

        TimeZone tz = TimeZone.getDefault();
        int offsetMinutes = tz.getOffset(date.getTime()) / 1000 / 60;
        int hours = Math.abs(offsetMinutes) / 60;
        int minutes = Math.abs(offsetMinutes) % 60;
        String sign = offsetMinutes >= 0 ? "+" : "-";

        return String.format("%d %s%02d%02d", unixTime, sign, hours, minutes);    
    }

    public static Commit parse(String data) {
        String[] lines = data.split("\n");
        String tree = null;
        String parent = null;
        String author = null;
        String email = null;
        StringBuilder message = new StringBuilder();
        boolean inMessage = false;

        for(String line : lines) {
            if(inMessage) {
                if(message.length() > 0) {
                    message.append("\n");
                }
                message.append(line);
            } else if (line.startsWith("tree ")) {
                tree = line.substring(5);
            } else if (line.startsWith("parent ")) {
                parent = line.substring(7);
            } else if (line.startsWith("author ")) {
                String authorLine = line.substring(7);
                int emailStart = authorLine.indexOf("<");
                int emailEnd = authorLine.indexOf(">");
                if(emailStart > 0 && emailEnd > emailStart) {
                    author = authorLine.substring(0, emailStart).trim();
                    email = authorLine.substring(emailStart + 1, emailEnd);
                }
            } else if (line.isEmpty()) {
                inMessage = true;
            }
        }

        return new Commit(tree, parent, author, email, message.toString().trim());
    }

    public String getTreeHash() {
        return treeHash;
    }

    public String getParentHash() {
        return parentHash;
    }

    public String getAuthorName() {
        return authorName;
    }

    public String getAuthorEmail() {
        return authorEmail;
    }

    public Date getTimestamp() {
        return timestamp;
    }

    public String getMessage() {
        return message;
    }

    @Override
    public String toString() {
        SimpleDateFormat sdf = new SimpleDateFormat("EEE MMM d HH:mm:ss yyyy Z");
        StringBuilder sb = new StringBuilder();

        sb.append("commit ").append(hash != null ? hash : "<no hash>").append("\n");
        sb.append("Author: ").append(authorName).append(" <").append(authorEmail).append(">\n");
        sb.append("Date:   ").append(sdf.format(timestamp)).append("\n");
        sb.append("\n    ").append(message.replace("\n", "\n    ")).append("\n");

        return sb.toString();
    }
}
