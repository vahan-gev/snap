package com.snap.commands;

import com.snap.core.*;
import com.snap.objects.*;
import com.snap.util.*;
import java.nio.file.*;

public class CheckoutCommand {
    
    public void execute(String[] args) {
        if (args.length == 0) {
            System.err.println("Usage: snap checkout <branch>");
            System.err.println("       snap checkout -b <new-branch>");
            return;
        }
        
        try {
            Path currentDir = Paths.get("").toAbsolutePath();
            Path repoRoot = Repository.findRepository(currentDir);
            
            if (repoRoot == null) {
                System.err.println("fatal: not a snap repository (or any of the parent directories): .snap");
                return;
            }
            
            Repository repo = new Repository(repoRoot);
            
            if ("-b".equals(args[0]) && args.length > 1) {
                createAndCheckout(repo, args[1]);
            } else {
                checkout(repo, args[0]);
            }
            
        } catch (Exception e) {
            System.err.println("Error during checkout: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void createAndCheckout(Repository repo, String branchName) throws Exception {
        if (repo.branchExists(branchName)) {
            System.err.println("fatal: A branch named '" + branchName + "' already exists.");
            return;
        }
        
        String currentCommit = repo.getHeadCommit();
        if (currentCommit == null) {
            System.err.println("fatal: You are on a branch yet to be born.");
            return;
        }
        
        repo.updateBranch(branchName, currentCommit);
        
        repo.setHeadToBranch(branchName);
        
        System.out.println("Switched to a new branch '" + branchName + "'");
    }
    
    private void checkout(Repository repo, String target) throws Exception {
        String targetCommit;
        boolean isBranch = repo.branchExists(target);
        
        if (isBranch) {
            targetCommit = repo.getBranchCommit(target);
            
            String currentBranch = repo.getCurrentBranch();
            if (target.equals(currentBranch)) {
                System.out.println("Already on '" + target + "'");
                return;
            }
        } else {
            targetCommit = target;
            
            SnapObject obj = repo.getObject(targetCommit);
            if (obj == null) {
                System.err.println("error: pathspec '" + target + "' did not match any file(s) known to snap");
                return;
            }
            if (!(obj instanceof Commit)) {
                System.err.println("error: '" + target + "' is not a commit");
                return;
            }
        }
        
        SnapObject commitObj = repo.getObject(targetCommit);
        if (!(commitObj instanceof Commit)) {
            System.err.println("error: '" + target + "' is not a commit");
            return;
        }
        
        Commit commit = (Commit) commitObj;
        
        updateWorkingDirectory(repo, commit);
        
        if (isBranch) {
            repo.setHeadToBranch(target);
            System.out.println("Switched to branch '" + target + "'");
        } else {
            repo.setHeadToCommit(targetCommit);
            System.out.println("Note: switching to '" + targetCommit.substring(0, 7) + "'.");
            System.out.println("");
            System.out.println("You are in 'detached HEAD' state.");
            System.out.println("HEAD is now at " + targetCommit.substring(0, 7));
        }
    }
    
    private void updateWorkingDirectory(Repository repo, Commit commit) throws Exception {
        SnapObject treeObj = repo.getObject(commit.getTreeHash());
        if (!(treeObj instanceof Tree)) {
            throw new Exception("Invalid commit: tree not found");
        }
        
        Tree tree = (Tree) treeObj;
        
        Index index = repo.getIndex();
        index.clear();
        
        checkoutTree(repo, tree, "", index);
        
        repo.saveIndex();
    }

    private void checkoutTree(Repository repo, Tree tree, String prefix, 
                             Index index) throws Exception {
        for (TreeEntry entry : tree.getEntries()) {
            String path = prefix.isEmpty() ? entry.getName() : prefix + "/" + entry.getName();
            
            if (entry.isTree()) {
                SnapObject subTree = repo.getObject(entry.getHash());
                if (subTree instanceof Tree) {
                    checkoutTree(repo, (Tree) subTree, path, index);
                }
            } else {
                SnapObject blob = repo.getObject(entry.getHash());
                if (blob instanceof Blob) {
                    Path filePath = repo.resolve(path);
                    FileUtil.writeFile(filePath, ((Blob) blob).getContent());
                    
                    index.add(path, entry.getHash(), entry.getMode());
                }
            }
        }
    }
}
