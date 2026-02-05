package com.snap.commands;

import com.snap.core.GlobalConfig;
import com.snap.util.*;
import com.snap.util.HttpUtil.HttpResponse;
import java.io.*;
import java.nio.file.*;
import java.util.*;

public class LoginCommand {

    private static final String DEFAULT_HOST = "https://snaphub-orcin.vercel.app";

    public void execute(String[] args) {
        try {
            Console console = System.console();
            BufferedReader reader = new BufferedReader(new InputStreamReader(System.in));

            String host = DEFAULT_HOST;
            for (int i = 0; i < args.length; i++) {
                if (args[i].equals("--host") && i + 1 < args.length) {
                    host = args[i + 1];
                }
            }

            System.out.println("Logging into SnapHub at " + host);
            System.out.println();

            System.out.print("Email: ");
            String email = reader.readLine();
            if (email == null || email.trim().isEmpty()) {
                System.err.println("Email is required");
                return;
            }

            String password;
            if (console != null) {
                char[] passwordChars = console.readPassword("Password: ");
                password = new String(passwordChars);
            } else {
                System.out.print("Password: ");
                password = reader.readLine();
            }

            if (password == null || password.trim().isEmpty()) {
                System.err.println("Password is required");
                return;
            }

            System.out.println();
            System.out.println("Authenticating...");

            HttpResponse response = HttpUtil.login(
                    host + "/api/auth/token",
                    email.trim(),
                    password);

            if (!response.isSuccess()) {
                Map<String, Object> error = JsonUtil.parseObject(response.body);
                String message = JsonUtil.getString(error, "error");
                System.err.println("Login failed: " + (message != null ? message : response.body));
                return;
            }

            Map<String, Object> data = JsonUtil.parseObject(response.body);
            String accessToken = JsonUtil.getString(data, "access_token");

            @SuppressWarnings("unchecked")
            Map<String, Object> user = (Map<String, Object>) data.get("user");
            String username = user != null ? JsonUtil.getString(user, "username") : null;

            if (accessToken == null) {
                System.err.println("Login failed: No access token received");
                return;
            }

            GlobalConfig globalConfig = new GlobalConfig();
            try {
                globalConfig.load();
            } catch (Exception ignored) {
            }

            globalConfig.setHost(host);
            globalConfig.setToken(accessToken);
            globalConfig.setUsername(username != null ? username : "");
            globalConfig.save();

            System.out.println("Logged in as " + (username != null ? username : email));
            System.out.println("Credentials saved to ~/.snapconfig");

        } catch (Exception e) {
            System.err.println("Login error: " + e.getMessage());
        }
    }
}
