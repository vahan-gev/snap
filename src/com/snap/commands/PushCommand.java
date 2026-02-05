package com.snap.commands;

import com.snap.core.*;
import com.snap.objects.*;
import com.snap.util.*;
import com.snap.util.HttpUtil.HttpResponse;
import java.io.*;
import java.nio.file.*;
import java.util.*;

public class PushCommand {
    
    private String accessToken;
    private Repository repo;
    
    public void execute(String[] args) {
        try {
            Path repoRoot = Repository.findRepository(Paths.get("").toAbsolutePath());
            if (repoRoot == null) {
                System.err.println("fatal: not a snap repository");
                return;
            }
            
            repo = new Repository(repoRoot);
            
            String remoteName = null;
            String branchName = null;
            boolean setUpstream = false;
            
            for (int i = 0; i < args.length; i++) {
                if (args[i].equals("-u") || args[i].equals("--set-upstream")) {
                    setUpstream = true;
                } else if (!args[i].startsWith("-")) {
                    if (remoteName == null) {
                        remoteName = args[i];
                    } else if (branchName == null) {
                        branchName = args[i];
                    }
                }
            }
            
            if (remoteName == null) {
                remoteName = "origin";
            }
            
            if (branchName == null) {
                branchName = repo.getCurrentBranch();
                if (branchName == null) {
                    System.err.println("fatal: You are not currently on a branch.");
                    return;
                }
            }
            
            Path remotesFile = repo.getSnapDir().resolve("remotes");
            Map<String, String> remotes = RemoteCommand.loadRemotes(remotesFile);
            
            if (!remotes.containsKey(remoteName)) {
                System.err.println("fatal: '" + remoteName + "' does not appear to be a snap repository");
                return;
            }
            
            String remoteUrl = remotes.get(remoteName);
            
            loadCredentials();
            
            if (accessToken == null) {
                System.err.println("fatal: Authentication required. Run 'snap login' first.");
                return;
            }
            
            String commitHash = repo.getBranchCommit(branchName);
            if (commitHash == null) {
                System.err.println("fatal: Branch '" + branchName + "' has no commits.");
                return;
            }
            
            System.out.println("Pushing to " + remoteUrl + "...");
            
            Set<String> objectsToPush = new HashSet<>();
            collectObjects(commitHash, objectsToPush);
            
            System.out.println("Collecting objects: " + objectsToPush.size() + " objects");
            
            List<Map<String, Object>> objectsList = new ArrayList<>();
            for (String hash : objectsToPush) {
                SnapObject obj = repo.getObject(hash);
                if (obj != null) {
                    Map<String, Object> objMap = new HashMap<>();
                    objMap.put("hash", hash);
                    objMap.put("type", obj.getType());
                    byte[] serialized = obj.serialize();
                    objMap.put("data", HttpUtil.encodeBase64(serialized));
                    objMap.put("size", serialized.length);
                    objectsList.add(objMap);
                }
            }
            
            String objectsJson = JsonUtil.buildObject("objects", objectsList);
            HttpResponse objectsResponse = HttpUtil.post(
                remoteUrl + "/objects",
                objectsJson,
                accessToken
            );
            
            if (!objectsResponse.isSuccess()) {
                System.err.println("fatal: Failed to push objects: " + objectsResponse.body);
                return;
            }
            
            List<Map<String, Object>> refsList = new ArrayList<>();
            Map<String, Object> refMap = new HashMap<>();
            refMap.put("name", "refs/heads/" + branchName);
            refMap.put("target_hash", commitHash);
            refsList.add(refMap);
            
            String refsJson = JsonUtil.buildObject("refs", refsList);
            HttpResponse refsResponse = HttpUtil.post(
                remoteUrl + "/refs",
                refsJson,
                accessToken
            );
            
            if (!refsResponse.isSuccess()) {
                System.err.println("fatal: Failed to update refs: " + refsResponse.body);
                return;
            }
            
            System.out.println("To " + remoteUrl);
            System.out.println(" * [new branch]      " + branchName + " -> " + branchName);
            System.out.println("Done.");
            
        } catch (Exception e) {
            System.err.println("Error pushing: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    private void collectObjects(String hash, Set<String> collected) throws IOException {
        if (collected.contains(hash) || hash.equals("0000000000000000000000000000000000000000")) {
            return;
        }
        
        SnapObject obj = repo.getObject(hash);
        if (obj == null) return;
        
        collected.add(hash);
        
        if (obj instanceof Commit) {
            Commit commit = (Commit) obj;
            collectObjects(commit.getTreeHash(), collected);
            if (commit.getParentHash() != null) {
                collectObjects(commit.getParentHash(), collected);
            }
        } else if (obj instanceof Tree) {
            Tree tree = (Tree) obj;
            for (TreeEntry entry : tree.getEntries()) {
                collectObjects(entry.getHash(), collected);
            }
        }
    }
    
    private void loadCredentials() {
        try {
            Path credentialsFile = Paths.get(System.getProperty("user.home"), ".snapconfig");
            if (Files.exists(credentialsFile)) {
                String content = FileUtil.readFileAsString(credentialsFile);
                String[] lines = content.split("\n");
                for (String line : lines) {
                    if (line.startsWith("token=")) {
                        accessToken = line.substring(6).trim();
                    }
                }
            }
        } catch (Exception e) {}
    }
}
