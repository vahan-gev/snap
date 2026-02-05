package com.snap.core;

import java.io.IOException;
import java.nio.file.*;

import com.snap.util.FileUtil;

/**
 * GlobalConfig manages user-wide configuration stored in ~/.snapconfig.
 * This includes authentication and author information that applies to all
 * repositories.
 */
public class GlobalConfig {
    private static final Path CONFIG_PATH = Paths.get(System.getProperty("user.home"), ".snapconfig");

    private String host;
    private String token;
    private String username;
    private String authorName;
    private String authorEmail;

    private static final String DEFAULT_AUTHOR_NAME = "Snap User";
    private static final String DEFAULT_AUTHOR_EMAIL = "user@snap.com";

    public GlobalConfig() {
        this.authorName = DEFAULT_AUTHOR_NAME;
        this.authorEmail = DEFAULT_AUTHOR_EMAIL;
    }

    public void load() throws IOException {
        if (!Files.exists(CONFIG_PATH)) {
            return;
        }

        String content = FileUtil.readFileAsString(CONFIG_PATH);
        String[] lines = content.split("\n");

        for (String line : lines) {
            if (line.isEmpty())
                continue;

            int eqIndex = line.indexOf('=');
            if (eqIndex > 0) {
                String key = line.substring(0, eqIndex).trim();
                String value = line.substring(eqIndex + 1).trim();

                switch (key) {
                    case "host":
                        this.host = value;
                        break;
                    case "token":
                        this.token = value;
                        break;
                    case "username":
                        this.username = value;
                        break;
                    case "authorName":
                        this.authorName = value;
                        break;
                    case "authorEmail":
                        this.authorEmail = value;
                        break;
                }
            }
        }
    }

    public void save() throws IOException {
        StringBuilder sb = new StringBuilder();

        if (host != null) {
            sb.append("host=").append(host).append("\n");
        }
        if (token != null) {
            sb.append("token=").append(token).append("\n");
        }
        if (username != null) {
            sb.append("username=").append(username).append("\n");
        }
        if (authorName != null && !authorName.equals(DEFAULT_AUTHOR_NAME)) {
            sb.append("authorName=").append(authorName).append("\n");
        }
        if (authorEmail != null && !authorEmail.equals(DEFAULT_AUTHOR_EMAIL)) {
            sb.append("authorEmail=").append(authorEmail).append("\n");
        }

        FileUtil.writeFile(CONFIG_PATH, sb.toString());
    }

    public String getHost() {
        return host;
    }

    public void setHost(String host) {
        this.host = host;
    }

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getAuthorName() {
        return authorName;
    }

    public void setAuthorName(String authorName) {
        this.authorName = authorName;
    }

    public String getAuthorEmail() {
        return authorEmail;
    }

    public void setAuthorEmail(String authorEmail) {
        this.authorEmail = authorEmail;
    }

    public boolean hasAuthorConfig() {
        return authorName != null && !authorName.equals(DEFAULT_AUTHOR_NAME);
    }

    public static Path getConfigPath() {
        return CONFIG_PATH;
    }
}
