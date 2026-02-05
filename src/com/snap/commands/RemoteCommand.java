package com.snap.commands;

import com.snap.core.*;
import com.snap.util.*;
import java.io.*;
import java.nio.file.*;
import java.util.*;

public class RemoteCommand {
    
    public void execute(String[] args) {
        try {
            Path repoRoot = Repository.findRepository(Paths.get("").toAbsolutePath());
            if (repoRoot == null) {
                System.err.println("fatal: not a snap repository");
                return;
            }
            
            Repository repo = new Repository(repoRoot);
            Path remotesFile = repo.getSnapDir().resolve("remotes");
            
            if (args.length == 0) {
                listRemotes(remotesFile);
                return;
            }
            
            String subCommand = args[0];
            
            switch (subCommand) {
                case "add":
                    if (args.length < 3) {
                        System.err.println("usage: snap remote add <name> <url>");
                        return;
                    }
                    addRemote(remotesFile, args[1], args[2]);
                    break;
                    
                case "remove":
                case "rm":
                    if (args.length < 2) {
                        System.err.println("usage: snap remote remove <name>");
                        return;
                    }
                    removeRemote(remotesFile, args[1]);
                    break;
                    
                case "-v":
                    listRemotesVerbose(remotesFile);
                    break;
                    
                default:
                    System.err.println("Unknown remote command: " + subCommand);
                    System.err.println("usage: snap remote [add <name> <url> | remove <name> | -v]");
            }
            
        } catch (Exception e) {
            System.err.println("Error: " + e.getMessage());
        }
    }
    
    private void listRemotes(Path remotesFile) throws IOException {
        Map<String, String> remotes = loadRemotes(remotesFile);
        for (String name : remotes.keySet()) {
            System.out.println(name);
        }
    }
    
    private void listRemotesVerbose(Path remotesFile) throws IOException {
        Map<String, String> remotes = loadRemotes(remotesFile);
        for (Map.Entry<String, String> entry : remotes.entrySet()) {
            System.out.println(entry.getKey() + "\t" + entry.getValue() + " (fetch)");
            System.out.println(entry.getKey() + "\t" + entry.getValue() + " (push)");
        }
    }
    
    private void addRemote(Path remotesFile, String name, String url) throws IOException {
        Map<String, String> remotes = loadRemotes(remotesFile);
        
        if (remotes.containsKey(name)) {
            System.err.println("fatal: remote " + name + " already exists.");
            return;
        }
        
        remotes.put(name, url);
        saveRemotes(remotesFile, remotes);
        System.out.println("Remote '" + name + "' added.");
    }
    
    private void removeRemote(Path remotesFile, String name) throws IOException {
        Map<String, String> remotes = loadRemotes(remotesFile);
        
        if (!remotes.containsKey(name)) {
            System.err.println("fatal: No such remote: " + name);
            return;
        }
        
        remotes.remove(name);
        saveRemotes(remotesFile, remotes);
        System.out.println("Remote '" + name + "' removed.");
    }
    
    public static Map<String, String> loadRemotes(Path remotesFile) throws IOException {
        Map<String, String> remotes = new LinkedHashMap<>();
        
        if (!Files.exists(remotesFile)) {
            return remotes;
        }
        
        String content = FileUtil.readFileAsString(remotesFile);
        String[] lines = content.split("\n");
        
        for (String line : lines) {
            line = line.trim();
            if (line.isEmpty()) continue;
            
            String[] parts = line.split("\\s+", 2);
            if (parts.length == 2) {
                remotes.put(parts[0], parts[1]);
            }
        }
        
        return remotes;
    }
    
    private void saveRemotes(Path remotesFile, Map<String, String> remotes) throws IOException {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> entry : remotes.entrySet()) {
            sb.append(entry.getKey()).append(" ").append(entry.getValue()).append("\n");
        }
        FileUtil.writeFile(remotesFile, sb.toString());
    }
}
