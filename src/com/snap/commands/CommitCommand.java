package com.snap.commands;

import com.snap.core.*;
import com.snap.core.Index.IndexEntry;
import com.snap.objects.*;
import java.util.*;
import java.nio.file.*;

public class CommitCommand {
    public void execute(String[] args) {
        try {
            String message = parseMessage(args);
            if (message == null) {
                System.err.println("Usage: snap commit -m \"Your message\"");
                return;
            }

            Path currentDir = Paths.get("").toAbsolutePath();
            Path repoRoot = Repository.findRepository(currentDir);

            if (repoRoot == null) {
                System.err.println("fatal: not a snap repository");
                return;
            }

            Repository repo = new Repository(repoRoot);
            repo.loadIndex();
            Index index = repo.getIndex();

            if (index.isEmpty()) {
                System.err.println("no changes added to commit");
                return;
            }

            String treeHash = buildTree(repo, index);
            String parentHash = repo.getHeadCommit();

            GlobalConfig globalConfig = new GlobalConfig();
            globalConfig.load();
            String authorName = globalConfig.getAuthorName();
            String authorEmail = globalConfig.getAuthorEmail();

            Commit commit = new Commit(treeHash, parentHash, authorName, authorEmail, message);
            String commitHash = repo.storeObject(commit);

            String branch = repo.getCurrentBranch();
            if (branch != null) {
                repo.updateBranch(branch, commitHash);
                System.out.println("[" + branch + " " + commitHash.substring(0, 7) + "] " + message);
            }
        } catch (Exception e) {
            System.err.println("Error: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private String parseMessage(String[] args) {
        for (int i = 0; i < args.length; i++) {
            if ("-m".equals(args[i]) && i + 1 < args.length) {
                return args[i + 1];
            }
        }
        return null;
    }

    private String buildTree(Repository repo, Index index) throws Exception {
        Map<String, Map<String, TreeEntryData>> directories = new TreeMap<>();
        directories.put("", new TreeMap<>());

        for (IndexEntry entry : index.getEntries()) {
            String path = entry.getPath();
            String[] parts = path.split("/");

            StringBuilder dirPath = new StringBuilder();
            for (int i = 0; i < parts.length - 1; i++) {
                if (i > 0)
                    dirPath.append("/");
                dirPath.append(parts[i]);
                directories.putIfAbsent(dirPath.toString(), new TreeMap<>());
            }

            String fileName = parts[parts.length - 1];
            String parentDir = parts.length > 1 ? path.substring(0, path.lastIndexOf('/')) : "";

            directories.get(parentDir).put(fileName,
                    new TreeEntryData("blob", entry.getHash(), entry.getMode()));
        }

        List<String> sortedDirs = new ArrayList<>(directories.keySet());
        sortedDirs.sort((a, b) -> {
            int lenA = a.isEmpty() ? 0 : a.split("/").length;
            int lenB = b.isEmpty() ? 0 : b.split("/").length;
            return lenB - lenA;
        });

        Map<String, String> treeHashes = new HashMap<>();

        for (String dirPath : sortedDirs) {
            Tree tree = new Tree();
            Map<String, TreeEntryData> contents = directories.get(dirPath);

            for (Map.Entry<String, TreeEntryData> e : contents.entrySet()) {
                String name = e.getKey();
                TreeEntryData data = e.getValue();
                tree.addEntry(new TreeEntry(data.mode, data.type, data.hash, name));
            }

            String treeHash = repo.storeObject(tree);
            treeHashes.put(dirPath, treeHash);

            if (!dirPath.isEmpty()) {
                String parentDir = dirPath.contains("/") ? dirPath.substring(0, dirPath.lastIndexOf('/')) : "";
                String dirName = dirPath.contains("/") ? dirPath.substring(dirPath.lastIndexOf('/') + 1) : dirPath;

                directories.get(parentDir).put(dirName,
                        new TreeEntryData("tree", treeHash, "040000"));
            }
        }

        return treeHashes.get("");
    }

    private static class TreeEntryData {
        String type, hash, mode;

        TreeEntryData(String type, String hash, String mode) {
            this.type = type;
            this.hash = hash;
            this.mode = mode;
        }
    }

}
