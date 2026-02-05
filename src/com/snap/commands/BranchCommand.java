package com.snap.commands;

import com.snap.core.*;
import java.nio.file.*;
import java.util.*;

public class BranchCommand {
    
    public void execute(String[] args) {
        try {
            Path currentDir = Paths.get("").toAbsolutePath();
            Path repoRoot = Repository.findRepository(currentDir);
            
            if (repoRoot == null) {
                System.err.println("fatal: not a snap repository (or any of the parent directories): .snap");
                return;
            }
            
            Repository repo = new Repository(repoRoot);
            
            if (args.length == 0) {
                listBranches(repo);
            } else if ("-d".equals(args[0]) && args.length > 1) {
                deleteBranch(repo, args[1]);
            } else {
                createBranch(repo, args[0]);
            }
            
        } catch (Exception e) {
            System.err.println("Error with branch: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    private void listBranches(Repository repo) throws Exception {
        List<String> branches = repo.getBranches();
        String currentBranch = repo.getCurrentBranch();
        
        if (branches.isEmpty()) {
            System.out.println("No branches yet. Create one with: snap branch <name>");
            return;
        }
        
        for (String branch : branches) {
            if (branch.equals(currentBranch)) {
                System.out.println("* " + branch);
            } else {
                System.out.println("  " + branch);
            }
        }
    }

    private void createBranch(Repository repo, String branchName) throws Exception {
        if (repo.branchExists(branchName)) {
            System.err.println("fatal: A branch named '" + branchName + "' already exists.");
            return;
        }
        
        String currentCommit = repo.getHeadCommit();
        if (currentCommit == null) {
            System.err.println("fatal: Not a valid object name: 'master'.");
            System.err.println("You need to make an initial commit first.");
            return;
        }
        
        repo.updateBranch(branchName, currentCommit);
        
        System.out.println("Created branch '" + branchName + "' at " + currentCommit.substring(0, 7));
    }
    
    private void deleteBranch(Repository repo, String branchName) throws Exception {
        if (!repo.branchExists(branchName)) {
            System.err.println("error: branch '" + branchName + "' not found.");
            return;
        }
        
        String currentBranch = repo.getCurrentBranch();
        if (branchName.equals(currentBranch)) {
            System.err.println("error: Cannot delete branch '" + branchName + "' checked out at '" + 
                repo.getWorkDir() + "'");
            return;
        }
        
        Path branchPath = repo.getSnapDir().resolve("refs/heads/" + branchName);
        java.nio.file.Files.delete(branchPath);
        
        System.out.println("Deleted branch " + branchName);
    }
}
