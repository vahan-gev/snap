package com.snap.commands;

import java.nio.file.*;

public class LogoutCommand {
    
    public void execute(String[] args) {
        try {
            Path credentialsFile = Paths.get(System.getProperty("user.home"), ".snapconfig");
            
            if (Files.exists(credentialsFile)) {
                Files.delete(credentialsFile);
                System.out.println("Logged out successfully.");
            } else {
                System.out.println("Not currently logged in.");
            }
            
        } catch (Exception e) {
            System.err.println("Error logging out: " + e.getMessage());
        }
    }
}
