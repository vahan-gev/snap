package com.snap.commands;

import com.snap.core.*;
import com.snap.objects.*;
import com.snap.util.*;
import java.nio.file.*;
import java.util.*;

public class RestoreCommand {

    public void execute(String[] args) {
        if (args.length == 0) {
            System.err.println("Usage: snap restore [--staged] [--source=<commit>] <file>...");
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
            repo.loadIndex();
            
            boolean staged = false;
            String sourceCommit = null;
            List<String> files = new ArrayList<>();
            
            for (String arg : args) {
                if ("--staged".equals(arg)) {
                    staged = true;
                } else if (arg.startsWith("--source=")) {
                    sourceCommit = arg.substring("--source=".length());
                } else if (!arg.startsWith("-")) {
                    files.add(arg);
                }
            }
            
            if (files.isEmpty()) {
                System.err.println("fatal: no file specified");
                return;
            }
            
            if (staged) {
                unstageFiles(repo, files);
            } else {
                String commitHash = sourceCommit != null ? sourceCommit : repo.getHeadCommit();
                if (commitHash == null) {
                    System.err.println("fatal: no commits yet, nothing to restore from");
                    return;
                }
                restoreFiles(repo, commitHash, files);
            }
            
        } catch (Exception e) {
            System.err.println("Error restoring files: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    private void restoreFiles(Repository repo, String commitHash, List<String> files) throws Exception {
        SnapObject commitObj = repo.getObject(commitHash);
        if (commitObj == null) {
            System.err.println("fatal: invalid commit: " + commitHash);
            return;
        }
        if (!(commitObj instanceof Commit)) {
            System.err.println("fatal: not a commit: " + commitHash);
            return;
        }
        
        Commit commit = (Commit) commitObj;
        
        Map<String, String> commitFiles = getFilesFromCommit(repo, commit);
        
        for (String filePath : files) {
            Path absPath = Paths.get("").toAbsolutePath().resolve(filePath).normalize();
            String relativePath = repo.relativize(absPath).replace("\\", "/");
            
            String blobHash = commitFiles.get(relativePath);
            
            if (blobHash == null) {
                System.err.println("error: pathspec '" + filePath + "' did not match any file(s) known to snap");
                continue;
            }
            
            SnapObject blobObj = repo.getObject(blobHash);
            if (!(blobObj instanceof Blob)) {
                System.err.println("error: invalid blob for " + filePath);
                continue;
            }
            
            Blob blob = (Blob) blobObj;
            
            Path targetPath = repo.resolve(relativePath);
            FileUtil.writeFile(targetPath, blob.getContent());
            
            Index index = repo.getIndex();
            index.add(relativePath, blobHash);
            repo.saveIndex();
            
            System.out.println("Restored '" + relativePath + "'");
        }
    }
    
    private void unstageFiles(Repository repo, List<String> files) throws Exception {
        String headCommit = repo.getHeadCommit();
        Map<String, String> headFiles = new HashMap<>();
        
        if (headCommit != null) {
            SnapObject commitObj = repo.getObject(headCommit);
            if (commitObj instanceof Commit) {
                headFiles = getFilesFromCommit(repo, (Commit) commitObj);
            }
        }
        
        Index index = repo.getIndex();
        
        for (String filePath : files) {
            Path absPath = Paths.get("").toAbsolutePath().resolve(filePath).normalize();
            String relativePath = repo.relativize(absPath).replace("\\", "/");
            
            if (index.get(relativePath) == null) {
                System.err.println("error: pathspec '" + filePath + "' did not match any file(s)");
                continue;
            }
            
            String headHash = headFiles.get(relativePath);
            
            if (headHash != null) {
                index.add(relativePath, headHash);
            } else {
                index.remove(relativePath);
            }
            
            System.out.println("Unstaged '" + relativePath + "'");
        }
        
        repo.saveIndex();
    }
    
    private Map<String, String> getFilesFromCommit(Repository repo, Commit commit) throws Exception {
        Map<String, String> files = new HashMap<>();
        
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
}
