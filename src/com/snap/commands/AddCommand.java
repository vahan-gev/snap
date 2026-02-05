package com.snap.commands;

import com.snap.core.*;
import com.snap.objects.*;
import com.snap.util.*;
import java.nio.file.*;
import java.util.*;
import java.io.IOException;

public class AddCommand {
    private List<String> ignorePatterns = new ArrayList<>();

    public void execute(String[] args) {
        if (args.length == 0) {
            System.err.println("Usage: snap add <file>...");
            return;
        }

        try {
            Path currentDir = Paths.get("").toAbsolutePath();
            Path repoRoot = Repository.findRepository(currentDir);

            if (repoRoot == null) {
                System.err.println("fatal: not a snap repository");
                return;
            }

            Repository repo = new Repository(repoRoot);
            repo.loadIndex();
            Index index = repo.getIndex();

            loadIgnorePatterns(repoRoot);

            for (String arg : args) {
                Path path = currentDir.resolve(arg).normalize();

                if (Files.isDirectory(path)) {
                    Files.walk(path)
                            .filter(Files::isRegularFile)
                            .filter(p -> !isSnapDir(repo, p) && !isGitDir(repo, p))
                            .filter(p -> !shouldIgnore(repo, p))
                            .forEach(p -> addFile(repo, index, p));
                } else if (Files.exists(path) && !shouldIgnore(repo, path)) {
                    addFile(repo, index, path);
                }
            }

            List<String> toRemove = new ArrayList<>();
            for (String indexedPath : index.getPaths()) {
                Path absPath = repo.resolve(indexedPath);

                boolean shouldRemove = false;

                if (!Files.exists(absPath)) {
                    shouldRemove = true;
                }
                else if (shouldIgnore(repo, absPath)) {
                    shouldRemove = true;
                }

                if (shouldRemove) {
                    boolean covered = false;
                    for (String arg : args) {
                        Path argPath = currentDir.resolve(arg).normalize();
                        if (absPath.startsWith(argPath)) {
                            covered = true;
                            break;
                        }
                    }

                    if (covered) {
                        toRemove.add(indexedPath);
                    }
                }
            }

            for (String path : toRemove) {
                index.remove(path);
                System.out.println("remove '" + path + "'");
            }

            repo.saveIndex();
        } catch (Exception e) {
            System.err.println("Error: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void loadIgnorePatterns(Path root) {
        Path ignoreFile = root.resolve(".snapignore");
        if (Files.exists(ignoreFile)) {
            try {
                List<String> lines = Files.readAllLines(ignoreFile);
                for (String line : lines) {
                    line = line.trim();
                    if (!line.isEmpty() && !line.startsWith("#")) {
                        ignorePatterns.add(line);
                    }
                }
            } catch (IOException e) {
                System.err.println("Warning: could not read .snapignore");
            }
        }
    }

    private boolean shouldIgnore(Repository repo, Path path) {
        String relative = repo.relativize(path).replace("\\", "/");

        for (String pattern : ignorePatterns) {
            if (pattern.endsWith("/")) {
                String dirPattern = pattern.substring(0, pattern.length() - 1);
                if (relative.equals(dirPattern) || relative.startsWith(pattern) || relative.contains("/" + pattern)) {
                    return true;
                }
            } else if (pattern.startsWith("*")) {
                String ext = pattern.substring(1);
                if (relative.endsWith(ext)) {
                    return true;
                }
            } else {
                if (relative.equals(pattern) || relative.endsWith("/" + pattern)) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean isSnapDir(Repository repo, Path path) {
        String relative = repo.relativize(path).replace("\\", "/");
        return relative.startsWith(".snap/") || relative.equals(".snap");
    }

    private boolean isGitDir(Repository repo, Path path) {
        String relative = repo.relativize(path).replace("\\", "/");
        return relative.startsWith(".git/") || relative.equals(".git");
    }

    private void addFile(Repository repo, Index index, Path filePath) {
        try {
            if (isSnapDir(repo, filePath) || isGitDir(repo, filePath))
                return;

            byte[] content = FileUtil.readFile(filePath);

            Blob blob = new Blob(content);
            String hash = repo.storeObject(blob);

            String relativePath = repo.relativize(filePath).replace("\\", "/");

            Index.IndexEntry existing = index.get(relativePath);
            if (existing != null && existing.getHash().equals(hash)) {
                return;
            }

            index.add(relativePath, hash);
            System.out.println("add '" + relativePath + "'");
        } catch (Exception e) {
            System.err.println("Error adding " + filePath + ": " + e.getMessage());
        }
    }
}
