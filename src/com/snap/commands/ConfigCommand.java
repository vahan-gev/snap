package com.snap.commands;

import com.snap.core.*;
import java.nio.file.*;

public class ConfigCommand {
    public void execute(String[] args) {
        try {
            if (args.length < 1) {
                printUsage();
                return;
            }

            String key = args[0];

            if (key.equals("authorName") || key.equals("authorEmail")) {
                handleGlobalConfig(args, key);
                return;
            }

            Path currentDir = Paths.get("").toAbsolutePath();
            Path repoRoot = Repository.findRepository(currentDir);

            if (repoRoot == null) {
                System.err.println("fatal: not a snap repository");
                return;
            }

            Repository repo = new Repository(repoRoot);
            Config config = repo.getConfig();
            config.load();

            if (args.length == 1) {
                String value = getConfigValue(config, key);
                if (value != null) {
                    System.out.println(value);
                } else {
                    System.err.println("error: key '" + key + "' is not set");
                }
                return;
            }

            String value = args[1];

            if (!setConfigValue(config, key, value)) {
                System.err.println("error: unknown key '" + key + "'");
                System.err.println("Available keys: authorName, authorEmail, description");
                return;
            }

            config.save();
            System.out.println("Config updated: " + key + " = " + value);

        } catch (Exception e) {
            System.err.println("Error: " + e.getMessage());
        }
    }

    private void handleGlobalConfig(String[] args, String key) throws Exception {
        GlobalConfig globalConfig = new GlobalConfig();
        globalConfig.load();

        if (args.length == 1) {
            String value = key.equals("authorName") ? globalConfig.getAuthorName() : globalConfig.getAuthorEmail();
            System.out.println(value);
            return;
        }

        String value = args[1];

        if (key.equals("authorName")) {
            globalConfig.setAuthorName(value);
        } else {
            globalConfig.setAuthorEmail(value);
        }

        globalConfig.save();
        System.out.println("Global config updated: " + key + " = " + value);
    }

    private String getConfigValue(Config config, String key) {
        switch (key) {
            case "description":
                return config.getDescription();
            default:
                return null;
        }
    }

    private boolean setConfigValue(Config config, String key, String value) {
        switch (key) {
            case "description":
                config.setDescription(value);
                return true;
            default:
                return false;
        }
    }

    private void printUsage() {
        System.err.println("Usage: snap config <key> [<value>]");
        System.err.println();
        System.err.println("Get or set configuration values.");
        System.err.println();
        System.err.println("Global keys (stored in ~/.snapconfig):");
        System.err.println("  authorName    Your name for commits");
        System.err.println("  authorEmail   Your email for commits");
        System.err.println();
        System.err.println("Repository keys (stored per-repo):");
        System.err.println("  description   Repository description");
        System.err.println();
        System.err.println("Examples:");
        System.err.println("  snap config authorName \"Your Name\"");
        System.err.println("  snap config authorEmail \"email@example.com\"");
        System.err.println("  snap config description \"My project\"");
        System.err.println("  snap config authorName              # prints current value");
    }
}
