package com.snap.commands;

import com.snap.core.*;
import com.snap.core.Index.IndexEntry;
import com.snap.objects.*;
import com.snap.util.*;
import java.nio.file.*;
import java.util.*;

public class StatusCommand {
    public void execute(String[] args) {
        try {
            Path currentDir = Paths.get("").toAbsolutePath();
            Path repoRoot = Repository.findRepository(currentDir);
            
            if (repoRoot == null) {
                System.err.println("fatal: not a snap repository (or any of the parent directories): .snap");
                return;
            }
            
            Repository repo = new Repository(repoRoot);
            
            repo.loadIndex();
            Index index = repo.getIndex();
            
            String branch = repo.getCurrentBranch();
            if (branch != null) {
                System.out.println("On branch " + branch);
            } else {
                String head = repo.getHeadCommit();
                if (head != null) {
                    System.out.println("HEAD detached at " + head.substring(0, 7));
                }
            }
            
            Map<String, String> headFiles = getHeadFiles(repo);
            
            Map<String, String> workingFiles = getWorkingFiles(repo);
            
            Map<String, String> indexedFiles = new HashMap<>();
            for (IndexEntry entry : index.getEntries()) {
                indexedFiles.put(entry.getPath(), entry.getHash());
            }
            
            List<String> stagedNew = new ArrayList<>();
            List<String> stagedModified = new ArrayList<>();
            List<String> stagedDeleted = new ArrayList<>();
            List<String> unstagedModified = new ArrayList<>();
            List<String> unstagedDeleted = new ArrayList<>();
            List<String> untracked = new ArrayList<>();
            
            for (String path : indexedFiles.keySet()) {
                String indexHash = indexedFiles.get(path);
                String headHash = headFiles.get(path);
                
                if (headHash == null) {
                    stagedNew.add(path);
                } else if (!indexHash.equals(headHash)) {
                    stagedModified.add(path);
                }
            }
            
            for (String path : headFiles.keySet()) {
                if (!indexedFiles.containsKey(path)) {
                    stagedDeleted.add(path);
                }
            }
            
            for (String path : indexedFiles.keySet()) {
                String indexHash = indexedFiles.get(path);
                String workingHash = workingFiles.get(path);
                
                if (workingHash == null) {
                    unstagedDeleted.add(path);
                } else if (!indexHash.equals(workingHash)) {
                    unstagedModified.add(path);
                }
            }
            
            for (String path : workingFiles.keySet()) {
                if (!indexedFiles.containsKey(path)) {
                    untracked.add(path);
                }
            }
            
            boolean hasOutput = false;
            
            if (!stagedNew.isEmpty() || !stagedModified.isEmpty() || !stagedDeleted.isEmpty()) {
                System.out.println("\nChanges to be committed:");
                System.out.println("  (use \"snap restore --staged <file>...\" to unstage)");
                for (String path : stagedNew) {
                    System.out.println("\tnew file:   " + path);
                }
                for (String path : stagedModified) {
                    System.out.println("\tmodified:   " + path);
                }
                for (String path : stagedDeleted) {
                    System.out.println("\tdeleted:    " + path);
                }
                hasOutput = true;
            }
            
            if (!unstagedModified.isEmpty() || !unstagedDeleted.isEmpty()) {
                System.out.println("\nChanges not staged for commit:");
                System.out.println("  (use \"snap add <file>...\" to update what will be committed)");
                for (String path : unstagedModified) {
                    System.out.println("\tmodified:   " + path);
                }
                for (String path : unstagedDeleted) {
                    System.out.println("\tdeleted:    " + path);
                }
                hasOutput = true;
            }
            
            if (!untracked.isEmpty()) {
                System.out.println("\nUntracked files:");
                System.out.println("  (use \"snap add <file>...\" to include in what will be committed)");
                for (String path : untracked) {
                    System.out.println("\t" + path);
                }
                hasOutput = true;
            }
            
            if (!hasOutput) {
                String headCommit = repo.getHeadCommit();
                if (headCommit == null) {
                    System.out.println("\nNo commits yet");
                } else {
                    System.out.println("\nnothing to commit, working tree clean");
                }
            }
            
        } catch (Exception e) {
            System.err.println("Error getting status: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    private Map<String, String> getHeadFiles(Repository repo) throws Exception {
        Map<String, String> files = new HashMap<>();
        
        String headCommit = repo.getHeadCommit();
        if (headCommit == null) {
            return files;
        }
        
        SnapObject commitObj = repo.getObject(headCommit);
        if (!(commitObj instanceof Commit)) {
            return files;
        }
        
        Commit commit = (Commit) commitObj;
        
        SnapObject treeObj = repo.getObject(commit.getTreeHash());
        if (!(treeObj instanceof Tree)) {
            return files;
        }
        
        collectFilesFromTree(repo, (Tree) treeObj, "", files);
        
        return files;
    }
    
    private void collectFilesFromTree(Repository repo, Tree tree, String prefix, 
                                      Map<String, String> files) throws Exception {
        for (TreeEntry entry : tree.getEntries()) {
            String path = prefix.isEmpty() ? entry.getName() : prefix + "/" + entry.getName();
            
            if (entry.isTree()) {
                SnapObject subTree = repo.getObject(entry.getHash());
                if (subTree instanceof Tree) {
                    collectFilesFromTree(repo, (Tree) subTree, path, files);
                }
            } else {
                files.put(path, entry.getHash());
            }
        }
    }
    
    private Map<String, String> getWorkingFiles(Repository repo) throws Exception {
        Map<String, String> files = new HashMap<>();
        Path workDir = repo.getWorkDir();
        
        Files.walk(workDir)
            .filter(Files::isRegularFile)
            .filter(p -> !p.toString().contains(".snap"))
            .forEach(filePath -> {
                try {
                    String relativePath = repo.relativize(filePath).replace("\\", "/");
                    byte[] content = FileUtil.readFile(filePath);
                    
                    Blob blob = new Blob(content);
                    String hash = HashUtil.sha1(blob.getFullData());
                    
                    files.put(relativePath, hash);
                } catch (Exception e) {}
            });
        
        return files;
    }
}
