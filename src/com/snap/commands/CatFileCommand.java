package com.snap.commands;

import com.snap.core.*;
import com.snap.objects.*;
import java.nio.file.*;

public class CatFileCommand {

    public void execute(String[] args) {
        if (args.length < 2) {
            System.err.println("Usage: snap cat-file <-t|-s|-p> <object>");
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
            
            String option = args[0];
            String hash = args[1];
            
            SnapObject obj = repo.getObject(hash);
            
            if (obj == null) {
                System.err.println("fatal: Not a valid object name " + hash);
                return;
            }
            
            switch (option) {
                case "-t":
                    System.out.println(obj.getType());
                    break;
                    
                case "-s":
                    System.out.println(obj.serialize().length);
                    break;
                    
                case "-p":
                    prettyPrint(obj);
                    break;
                    
                default:
                    System.err.println("Unknown option: " + option);
                    System.err.println("Usage: snap cat-file <-t|-s|-p> <object>");
            }
            
        } catch (Exception e) {
            System.err.println("Error reading object: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void prettyPrint(SnapObject obj) {
        if (obj instanceof Blob) {
            System.out.print(((Blob) obj).getContentAsString());
        } else if (obj instanceof Tree) {
            System.out.print(obj.toString());
        } else if (obj instanceof Commit) {
            System.out.print(new String(obj.serialize()));
        }
    }
}
