package com.snap.core;

import java.io.IOException;
import java.nio.file.*;

import com.snap.util.FileUtil;

public class Config {
    private Path configPath;

    private String description;

    private static final String DESCRIPTION_KEY = "description";

    private static final String DEFAULT_DESCRIPTION = "Unnamed repository";

    private static final String CONFIG_FORMAT = "[core]\n\trepositoryformatversion = 0\n\tdescription = %s\n";
    
    public Config(Path snapDir) {
        this.configPath = snapDir.resolve("config");
        this.description = DEFAULT_DESCRIPTION;
    }

    public void load() throws IOException {
        if(!Files.exists(configPath)) {
            return;
        }

        String content = FileUtil.readFileAsString(configPath);
        String[] lines = content.split("\n");

        for(String line : lines) {
            if(line.isEmpty()) continue;

            String trimmedLine = line.trim();
            
            String[] parts = trimmedLine.split(" = ");
            if(parts.length == 2) {
                String key = parts[0].trim();
                String value = parts[1].trim();
                
                if(key.equals(DESCRIPTION_KEY)) {
                    this.setDescription(value);
                }
            }
        }
    }

    public void save() throws IOException {
        String content = String.format(CONFIG_FORMAT, description);
        FileUtil.writeFile(configPath, content);
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }
}
