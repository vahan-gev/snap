package com.snap.commands;

import com.snap.core.*;
import com.snap.core.Index.IndexEntry;
import com.snap.objects.*;
import com.snap.util.*;
import java.nio.file.*;
import java.util.*;

public class DiffCommand {
    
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
            
            boolean staged = false;
            for (String arg : args) {
                if ("--staged".equals(arg) || "--cached".equals(arg)) {
                    staged = true;
                }
            }
            
            if (staged) {
                diffStaged(repo);
            } else {
                diffWorking(repo);
            }
            
        } catch (Exception e) {
            System.err.println("Error showing diff: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    private void diffWorking(Repository repo) throws Exception {
        Index index = repo.getIndex();
        boolean hasDiff = false;
        
        for (IndexEntry entry : index.getEntries()) {
            Path filePath = repo.resolve(entry.getPath());
            
            if (!Files.exists(filePath)) {
                printDiffHeader(entry.getPath(), "deleted");
                SnapObject blob = repo.getObject(entry.getHash());
                if (blob instanceof Blob) {
                    String[] oldLines = ((Blob) blob).getContentAsString().split("\n", -1);
                    for (String line : oldLines) {
                        System.out.println("-" + line);
                    }
                }
                hasDiff = true;
                continue;
            }
            
            byte[] currentContent = FileUtil.readFile(filePath);
            Blob currentBlob = new Blob(currentContent);
            String currentHash = HashUtil.sha1(currentBlob.getFullData());
            
            if (!currentHash.equals(entry.getHash())) {
                printDiffHeader(entry.getPath(), "modified");
                
                SnapObject oldBlob = repo.getObject(entry.getHash());
                String oldContent = "";
                if (oldBlob instanceof Blob) {
                    oldContent = ((Blob) oldBlob).getContentAsString();
                }
                
                String newContent = new String(currentContent);
                printLineDiff(oldContent, newContent);
                hasDiff = true;
            }
        }
        
        if (!hasDiff) {}
    }

    private void diffStaged(Repository repo) throws Exception {
        Index index = repo.getIndex();
        Map<String, String> headFiles = getHeadFiles(repo);
        boolean hasDiff = false;
        
        for (IndexEntry entry : index.getEntries()) {
            String headHash = headFiles.get(entry.getPath());
            
            if (headHash == null) {
                printDiffHeader(entry.getPath(), "new file");
                SnapObject blob = repo.getObject(entry.getHash());
                if (blob instanceof Blob) {
                    String[] lines = ((Blob) blob).getContentAsString().split("\n", -1);
                    for (String line : lines) {
                        System.out.println("+" + line);
                    }
                }
                hasDiff = true;
            } else if (!headHash.equals(entry.getHash())) {
                printDiffHeader(entry.getPath(), "modified");
                
                SnapObject oldBlob = repo.getObject(headHash);
                SnapObject newBlob = repo.getObject(entry.getHash());
                
                String oldContent = "";
                String newContent = "";
                
                if (oldBlob instanceof Blob) {
                    oldContent = ((Blob) oldBlob).getContentAsString();
                }
                if (newBlob instanceof Blob) {
                    newContent = ((Blob) newBlob).getContentAsString();
                }
                
                printLineDiff(oldContent, newContent);
                hasDiff = true;
            }
        }
        
        Set<String> indexedPaths = index.getPaths();
        for (String path : headFiles.keySet()) {
            if (!indexedPaths.contains(path)) {
                printDiffHeader(path, "deleted");
                SnapObject blob = repo.getObject(headFiles.get(path));
                if (blob instanceof Blob) {
                    String[] lines = ((Blob) blob).getContentAsString().split("\n", -1);
                    for (String line : lines) {
                        System.out.println("-" + line);
                    }
                }
                hasDiff = true;
            }
        }
    }

    private void printDiffHeader(String path, String status) {
        System.out.println("diff --snap a/" + path + " b/" + path);
        System.out.println(status + " mode");
        System.out.println("--- a/" + path);
        System.out.println("+++ b/" + path);
    }
    
    
    private void printLineDiff(String oldContent, String newContent) {
        String[] oldLines = oldContent.split("\n", -1);
        String[] newLines = newContent.split("\n", -1);
        
        int commonPrefix = 0;
        int minLen = Math.min(oldLines.length, newLines.length);
        
        while (commonPrefix < minLen && oldLines[commonPrefix].equals(newLines[commonPrefix])) {
            commonPrefix++;
        }
        
        int commonSuffix = 0;
        while (commonSuffix < minLen - commonPrefix && 
               oldLines[oldLines.length - 1 - commonSuffix].equals(
                   newLines[newLines.length - 1 - commonSuffix])) {
            commonSuffix++;
        }
        
        int contextLines = Math.min(3, commonPrefix);
        for (int i = commonPrefix - contextLines; i < commonPrefix; i++) {
            if (i >= 0) {
                System.out.println(" " + oldLines[i]);
            }
        }
        
        for (int i = commonPrefix; i < oldLines.length - commonSuffix; i++) {
            System.out.println("-" + oldLines[i]);
        }
        
        for (int i = commonPrefix; i < newLines.length - commonSuffix; i++) {
            System.out.println("+" + newLines[i]);
        }
        
        contextLines = Math.min(3, commonSuffix);
        for (int i = 0; i < contextLines; i++) {
            int idx = oldLines.length - commonSuffix + i;
            if (idx < oldLines.length) {
                System.out.println(" " + oldLines[idx]);
            }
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
}
