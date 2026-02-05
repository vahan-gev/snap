package com.snap.core;

import com.snap.objects.*;
import com.snap.util.*;
import java.io.*;
import java.nio.file.*;
import java.util.*;

public class Repository {
    private Path workDir;
    private Path snapDir;
    private ObjectStore objectStore;
    private Index index;
    private Config config;
    private static final String SNAP_DIR = ".snap";

    public Repository(Path workDir) {
        this.workDir = workDir;
        this.snapDir = workDir.resolve(SNAP_DIR);
        this.objectStore = new ObjectStore(snapDir);
        this.index = new Index(snapDir);
        this.config = new Config(snapDir);
        try {
            this.config.load();
        } catch (IOException e) {}
    }

    public void init() throws IOException {
        Files.createDirectories(snapDir);
        Files.createDirectories(snapDir.resolve("objects"));
        Files.createDirectories(snapDir.resolve("refs/heads"));
        Files.createDirectories(snapDir.resolve("refs/tags"));

        FileUtil.writeFile(snapDir.resolve("HEAD"), "ref: refs/heads/master\n");

        FileUtil.writeFile(snapDir.resolve("config"), "[core]\n\trepositoryformatversion = 0\n\tdescription = Unnamed repository\n");
    }

    public boolean isValid() {
        return Files.isDirectory(snapDir) && Files.exists(snapDir.resolve("HEAD"));
    }

    public static Path findRepository(Path startDir) {
        Path current = startDir.toAbsolutePath();

        while(current != null) {
            if(Files.isDirectory(current.resolve(SNAP_DIR))) {
                return current;
            }
            current = current.getParent();
        }

        return null;
    }

    public String storeObject(SnapObject obj) throws IOException {
        return objectStore.store(obj);
    }
    
    public void storeObjectRaw(String hash, String type, byte[] content) throws IOException {
        objectStore.storeRaw(hash, type, content);
    }

    public SnapObject getObject(String hash) throws IOException {
        return objectStore.retrieve(hash);
    }

    public Index getIndex() {
        return index;
    }

    public void loadIndex() throws IOException {
        index.load();
    }

    public void saveIndex() throws IOException {
        index.save();
    }

    public String getHead() throws IOException {
        Path headPath = snapDir.resolve("HEAD");
        if(!Files.exists(headPath)) return null;
        return FileUtil.readFileAsString(headPath).trim();
    }

    public String getHeadCommit() throws IOException {
        String head = getHead();
        if(head == null) return null;

        if(head.startsWith("ref: ")) {
            String refPath = head.substring(5);
            Path refFile = snapDir.resolve(refPath);
            if(!Files.exists(refFile)) return null;
            return FileUtil.readFileAsString(refFile).trim();
        }

        return head;
    }

    public String getCurrentBranch() throws IOException {
        String head = getHead();
        if(head != null && head.startsWith("ref: refs/heads/")) {
            return head.substring("ref: refs/heads/".length());
        }
        return null;
    }

    public void setHeadToBranch(String branchName) throws IOException {
        FileUtil.writeFile(snapDir.resolve("HEAD"), "ref: refs/heads/" + branchName + "\n");
    }

    public void setHeadToCommit(String commitHash) throws IOException {
        FileUtil.writeFile(snapDir.resolve("HEAD"), commitHash + "\n");
    }

    public void updateBranch(String branchName, String commitHash) throws IOException {
        Path branchPath = snapDir.resolve("refs/heads/" + branchName);
        FileUtil.writeFile(branchPath, commitHash + "\n");
    }

    public String getBranchCommit(String branchName) throws IOException {
        Path branchPath = snapDir.resolve("refs/heads/" + branchName);
        if(!Files.exists(branchPath)) return null;
        return FileUtil.readFileAsString(branchPath).trim();
    }

    public List<String> getBranches() throws IOException {
        List<String> branches = new ArrayList<>();
        Path headsDir = snapDir.resolve("refs/heads");

        if(Files.isDirectory(headsDir)) {
            try (DirectoryStream<Path> stream = Files.newDirectoryStream(headsDir)) {
                for(Path path : stream) {
                    branches.add(path.getFileName().toString());
                }
            }
        }

        Collections.sort(branches);
        return branches;
    }

    public boolean branchExists(String branchName) {
        return Files.exists(snapDir.resolve("refs/heads/" + branchName));
    }

    public Path getWorkDir() { return workDir; }
    public Path getSnapDir() { return snapDir; }

    public String relativize(Path absolutePath) {
        return workDir.relativize(absolutePath).toString();
    }

    public Path resolve(String relativePath) {
        return workDir.resolve(relativePath);
    }

    public Config getConfig() {
        return config;
    }
}
