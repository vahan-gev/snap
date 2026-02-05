package com.snap.commands;

import com.snap.core.*;
import com.snap.objects.*;
import java.nio.file.*;

public class LogCommand {
    
    public void execute(String[] args) {
        try {
            int maxCount = Integer.MAX_VALUE;
            boolean oneline = false;
            
            for (int i = 0; i < args.length; i++) {
                if ("-n".equals(args[i]) && i + 1 < args.length) {
                    maxCount = Integer.parseInt(args[i + 1]);
                    i++;
                } else if ("--oneline".equals(args[i])) {
                    oneline = true;
                }
            }
            
            Path currentDir = Paths.get("").toAbsolutePath();
            Path repoRoot = Repository.findRepository(currentDir);
            
            if (repoRoot == null) {
                System.err.println("fatal: not a snap repository (or any of the parent directories): .snap");
                return;
            }
            
            Repository repo = new Repository(repoRoot);
            
            String commitHash = repo.getHeadCommit();
            
            if (commitHash == null) {
                System.err.println("fatal: your current branch 'master' does not have any commits yet");
                return;
            }
            
            int count = 0;
            while (commitHash != null && count < maxCount) {
                SnapObject obj = repo.getObject(commitHash);
                
                if (!(obj instanceof Commit)) {
                    System.err.println("fatal: bad object " + commitHash);
                    break;
                }
                
                Commit commit = (Commit) obj;
                commit.setHash(commitHash);
                
                if (oneline) {
                    printOneline(commit);
                } else {
                    printFull(commit);
                }
                
                commitHash = commit.getParentHash();
                count++;
            }
            
        } catch (Exception e) {
            System.err.println("Error showing log: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    private void printFull(Commit commit) {
        System.out.println(commit.toString());
    }
    
    private void printOneline(Commit commit) {
        String shortHash = commit.getHash().substring(0, 7);
        String message = commit.getMessage();
        int newline = message.indexOf('\n');
        if (newline > 0) {
            message = message.substring(0, newline);
        }
        System.out.println(shortHash + " " + message);
    }
}
