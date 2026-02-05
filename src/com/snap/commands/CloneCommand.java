package com.snap.commands;

import com.snap.core.*;
import com.snap.core.Index.IndexEntry;
import com.snap.objects.*;
import com.snap.util.*;
import com.snap.util.HttpUtil.HttpResponse;
import java.nio.file.*;
import java.util.*;

public class CloneCommand {

    public void execute(String[] args) {
        if (args.length == 0) {
            System.err.println("Usage: snap clone <repository> [directory]");
            return;
        }

        try {
            String sourcePath = args[0];
            String targetName;

            if (args.length > 1) {
                targetName = args[1];
            } else {
                if (sourcePath.startsWith("http://") || sourcePath.startsWith("https://")) {
                    String[] parts = sourcePath.split("/");
                    targetName = parts[parts.length - 1];
                } else {
                    Path sourceP = Paths.get(sourcePath);
                    targetName = sourceP.getFileName().toString();
                }
            }

            Path currentDir = Paths.get("").toAbsolutePath();
            Path targetDir = currentDir.resolve(targetName).normalize();

            if (Files.exists(targetDir)) {
                System.err.println("fatal: destination path '" + targetName + "' already exists");
                return;
            }

            if (sourcePath.startsWith("http://") || sourcePath.startsWith("https://")) {
                cloneFromHttp(sourcePath, targetDir, targetName);
            } else {
                cloneFromLocal(sourcePath, targetDir, targetName, currentDir);
            }

        } catch (Exception e) {
            System.err.println("Error cloning repository: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void cloneFromHttp(String url, Path targetDir, String targetName) throws Exception {
        System.out.println("Cloning into '" + targetName + "'...");

        String accessToken = loadAccessToken();

        HttpResponse infoResponse = HttpUtil.get(url + "/info", accessToken);
        if (!infoResponse.isSuccess()) {
            if (infoResponse.statusCode == 401 || infoResponse.statusCode == 403) {
                System.err.println("fatal: Authentication failed or token expired.");
                System.err.println("Please run 'snap login' to authenticate and try again.");
            } else {
                System.err.println("fatal: repository not found or access denied");
            }
            return;
        }

        Map<String, Object> info = JsonUtil.parseObject(infoResponse.body);
        List<Map<String, Object>> refs = JsonUtil.getObjectArray(info, "refs");

        if (refs.isEmpty()) {
            System.err.println("warning: empty repository");
        }

        Files.createDirectories(targetDir);
        Repository target = new Repository(targetDir);
        target.init();

        List<String> wants = new ArrayList<>();
        for (Map<String, Object> ref : refs) {
            String hash = JsonUtil.getString(ref, "target_hash");
            if (hash != null && !hash.equals("0000000000000000000000000000000000000000")) {
                wants.add(hash);
            }
        }

        if (!wants.isEmpty()) {
            Thread spinnerThread = startSpinner("Receiving objects");
            String fetchJson = JsonUtil.buildObject("wants", wants);
            HttpResponse fetchResponse = HttpUtil.post(url + "/fetch", fetchJson, accessToken);
            stopSpinner(spinnerThread);

            if (!fetchResponse.isSuccess()) {
                if (fetchResponse.statusCode == 401 || fetchResponse.statusCode == 403) {
                    System.err.println("fatal: Authentication failed or token expired.");
                    System.err.println("Please run 'snap login' to authenticate and try again.");
                } else {
                    System.err.println("fatal: failed to fetch objects: " + fetchResponse.body);
                }
                return;
            }

            Map<String, Object> fetchData = JsonUtil.parseObject(fetchResponse.body);
            List<Map<String, Object>> objects = JsonUtil.getObjectArray(fetchData, "objects");

            for (Map<String, Object> obj : objects) {
                String hash = JsonUtil.getString(obj, "hash");
                String type = JsonUtil.getString(obj, "type");
                String data = JsonUtil.getString(obj, "data");

                byte[] content = HttpUtil.decodeBase64(data);
                target.storeObjectRaw(hash, type, content);
            }
        }

        String defaultBranch = "master";
        Map<String, Object> repoInfo = (Map<String, Object>) info.get("repository");
        if (repoInfo != null) {
            String branch = JsonUtil.getString(repoInfo, "default_branch");
            if (branch != null)
                defaultBranch = branch;
        }

        for (Map<String, Object> ref : refs) {
            String name = JsonUtil.getString(ref, "name");
            String hash = JsonUtil.getString(ref, "target_hash");

            if (name != null && hash != null && name.startsWith("refs/heads/")) {
                String branchName = name.substring("refs/heads/".length());
                target.updateBranch(branchName, hash);
            }
        }

        target.setHeadToBranch(defaultBranch);

        String headCommit = target.getHeadCommit();
        if (headCommit != null && !headCommit.equals("0000000000000000000000000000000000000000")) {
            checkoutCommit(target, headCommit);
        }

        Path remotesFile = target.getSnapDir().resolve("remotes");
        FileUtil.writeFile(remotesFile, "origin " + url + "\n");

        System.out.println("Done.");
    }

    private void cloneFromLocal(String sourcePath, Path targetDir, String targetName, Path currentDir)
            throws Exception {
        Path sourceDir = currentDir.resolve(sourcePath).normalize();

        Path sourceRepoRoot = Repository.findRepository(sourceDir);
        if (sourceRepoRoot == null) {
            System.err.println("fatal: repository '" + sourcePath + "' does not exist");
            return;
        }

        System.out.println("Cloning into '" + targetName + "'...");

        Files.createDirectories(targetDir);
        Repository source = new Repository(sourceRepoRoot);
        Repository target = new Repository(targetDir);
        target.init();

        copyObjects(source, target);

        copyBranches(source, target);

        String sourceBranch = source.getCurrentBranch();
        if (sourceBranch != null) {
            target.setHeadToBranch(sourceBranch);
        }

        String headCommit = target.getHeadCommit();
        if (headCommit != null) {
            checkoutCommit(target, headCommit);
        }

        System.out.println("Done.");
    }

    private void copyObjects(Repository source, Repository target) throws Exception {
        Path sourceObjects = source.getSnapDir().resolve("objects");
        Path targetObjects = target.getSnapDir().resolve("objects");

        if (!Files.exists(sourceObjects)) {
            return;
        }

        Files.walk(sourceObjects)
                .filter(Files::isRegularFile)
                .forEach(objectFile -> {
                    try {
                        Path relativePath = sourceObjects.relativize(objectFile);
                        Path targetFile = targetObjects.resolve(relativePath);

                        Files.createDirectories(targetFile.getParent());
                        Files.copy(objectFile, targetFile);
                    } catch (Exception e) {
                        System.err.println("Warning: Could not copy object: " + e.getMessage());
                    }
                });
    }

    private void copyBranches(Repository source, Repository target) throws Exception {
        List<String> branches = source.getBranches();

        for (String branch : branches) {
            String commit = source.getBranchCommit(branch);
            if (commit != null) {
                target.updateBranch(branch, commit);
            }
        }
    }

    private void checkoutCommit(Repository repo, String commitHash) throws Exception {
        SnapObject commitObj = repo.getObject(commitHash);
        if (!(commitObj instanceof Commit)) {
            return;
        }

        Commit commit = (Commit) commitObj;
        SnapObject treeObj = repo.getObject(commit.getTreeHash());
        if (!(treeObj instanceof Tree)) {
            return;
        }

        Index index = repo.getIndex();
        checkoutTree(repo, (Tree) treeObj, "", index);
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

    private String loadAccessToken() {
        try {
            Path credentialsFile = Paths.get(System.getProperty("user.home"), ".snapconfig");
            if (Files.exists(credentialsFile)) {
                String content = FileUtil.readFileAsString(credentialsFile);
                String[] lines = content.split("\n");
                for (String line : lines) {
                    if (line.startsWith("token=")) {
                        return line.substring(6).trim();
                    }
                }
            }
        } catch (Exception e) {}
        return null;
    }

    private volatile boolean spinnerRunning = false;

    private Thread startSpinner(String message) {
        spinnerRunning = true;
        Thread thread = new Thread(() -> {
            String[] frames = { "|", "/", "-", "\\" };
            int i = 0;
            while (spinnerRunning) {
                System.out.print("\r" + message + "... " + frames[i % frames.length]);
                System.out.flush();
                i++;
                try {
                    Thread.sleep(100);
                } catch (InterruptedException e) {
                    break;
                }
            }
            System.out.print("\r" + message + "... done\n");
            System.out.flush();
        });
        thread.start();
        return thread;
    }

    private void stopSpinner(Thread spinnerThread) {
        spinnerRunning = false;
        try {
            spinnerThread.join(500);
        } catch (InterruptedException e) {}
    }
}
