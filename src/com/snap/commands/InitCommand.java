package com.snap.commands;

import com.snap.core.*;
import java.nio.file.*;

public class InitCommand {
    public void execute(String[] args) {
        try {
            Path targetDir;
            if(args.length > 0) {
                targetDir = Paths.get(args[0]).toAbsolutePath();
            } else {
                targetDir = Paths.get("").toAbsolutePath();
            }

            if(!Files.exists(targetDir)) {
                Files.createDirectories(targetDir);
            }

            Repository repo = new Repository(targetDir);

            if(repo.isValid()) {
                System.out.println("Reinitialized existing Snap repository in " + repo.getSnapDir().toAbsolutePath());
                return;
            }

            repo.init();
            System.out.println("Initialized empty Snap repository in " + repo.getSnapDir().toAbsolutePath());
        } catch(Exception e) {
            System.err.println("Error: " + e.getMessage());
        }
    }
}
