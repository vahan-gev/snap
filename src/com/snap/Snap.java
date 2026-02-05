package com.snap;

import com.snap.commands.*;
import java.util.Arrays;

public class Snap {
    public static void main(String[] args) {
        if(args.length == 0) {
            printUsage();
            return;
        }

        String command = args[0];
        String[] commandArgs = Arrays.copyOfRange(args, 1, args.length);

        switch (command) {
            case "init":
                new InitCommand().execute(commandArgs);
                break;
            case "add":
                new AddCommand().execute(commandArgs);
                break;
            case "commit":
                new CommitCommand().execute(commandArgs);
                break;
            case "status":
                new StatusCommand().execute(commandArgs);
                break;
            case "log":
                new LogCommand().execute(commandArgs);
                break;
            case "branch":
                new BranchCommand().execute(commandArgs);
                break;
            case "checkout":
                new CheckoutCommand().execute(commandArgs);
                break;
            case "restore":
                new RestoreCommand().execute(commandArgs);
                break;
            case "diff":
                new DiffCommand().execute(commandArgs);
                break;
            case "clone":
                new CloneCommand().execute(commandArgs);
                break;
            case "cat-file":
                new CatFileCommand().execute(commandArgs);
                break;
            case "config":
                new ConfigCommand().execute(commandArgs);
                break;
            case "remote":
                new RemoteCommand().execute(commandArgs);
                break;
            case "push":
                new PushCommand().execute(commandArgs);
                break;
            case "login":
                new LoginCommand().execute(commandArgs);
                break;
            case "logout":
                new LogoutCommand().execute(commandArgs);
                break;
            case "help":
                printHelp();
                break;
            default:
                System.err.println("Unknown command: " + command);
                System.err.println("Run 'snap help' for usage.");
        }
    }

    private static void printUsage() {
        System.out.println("usage: snap <command> [<args>]");
        System.out.println();
        System.out.println("Commands:");
        System.out.println("   init       Create a new repository");
        System.out.println("   add        Stage files");
        System.out.println("   commit     Create a commit");
        System.out.println("   status     Show status");
        System.out.println("   log        Show history");
        System.out.println("   branch     Manage branches");
        System.out.println("   checkout   Switch branches");
        System.out.println("   restore    Restore files");
        System.out.println("   config     Get/set config values");
        System.out.println("   remote     Manage remotes");
        System.out.println("   push       Push to remote");
        System.out.println("   clone      Clone a repository");
        System.out.println("   login      Login to SnapHub");
        System.out.println("   logout     Logout from SnapHub");
        System.out.println();
        System.out.println("Run 'snap help' for more information.");
    }

    private static void printHelp() {
        System.out.println("Snap - A Simple Git Implementation in Java");
        System.out.println("==========================================");
        System.out.println();
        System.out.println("Snap is an educational implementation of Git that demonstrates");
        System.out.println("how version control systems work under the hood.");
        System.out.println();
        System.out.println("COMMANDS:");
        System.out.println();
        System.out.println("  init [directory]");
        System.out.println("      Create an empty snap repository or reinitialize an existing one.");
        System.out.println();
        System.out.println("  clone <source> [directory]");
        System.out.println("      Clone a repository. Supports local paths and HTTP URLs.");
        System.out.println("      Examples:");
        System.out.println("        snap clone ../my-project");
        System.out.println("        snap clone https://snaphub-orcin.vercel.app/api/git/user/repo");
        System.out.println();
        System.out.println("  add <file>...");
        System.out.println("      Add file contents to the staging area (index).");
        System.out.println("      Use '.' to add all files in the current directory.");
        System.out.println();
        System.out.println("  commit -m <message>");
        System.out.println("      Record changes to the repository with a commit message.");
        System.out.println();
        System.out.println("  status");
        System.out.println("      Show the status of the working tree.");
        System.out.println("      Shows staged, unstaged, and untracked files.");
        System.out.println();
        System.out.println("  log [-n <number>] [--oneline]");
        System.out.println("      Show commit history.");
        System.out.println("      -n <number>: Limit to last N commits");
        System.out.println("      --oneline: Show compact format");
        System.out.println();
        System.out.println("  branch [<name>] [-d <name>]");
        System.out.println("      List, create, or delete branches.");
        System.out.println("      No args: list branches (* marks current)");
        System.out.println("      <name>: create a new branch");
        System.out.println("      -d <name>: delete a branch");
        System.out.println();
        System.out.println("  checkout <branch> | -b <new-branch>");
        System.out.println("      Switch branches or create and switch to a new branch.");
        System.out.println("      -b <name>: create and checkout new branch");
        System.out.println();
        System.out.println("  diff [--staged]");
        System.out.println("      Show differences.");
        System.out.println("      No args: working directory vs index");
        System.out.println("      --staged: index vs last commit");
        System.out.println();
        System.out.println("  restore [--staged] [--source=<commit>] <file>...");
        System.out.println("      Restore files from a commit.");
        System.out.println("      No flags: restore file from last commit (discard changes)");
        System.out.println("      --staged: unstage file (remove from index)");
        System.out.println("      --source=HASH: restore from specific commit");
        System.out.println();
        System.out.println("  cat-file <-t|-s|-p> <object>");
        System.out.println("      Show information about repository objects.");
        System.out.println("      -t: show object type");
        System.out.println("      -s: show object size");
        System.out.println("      -p: pretty-print object content");
        System.out.println();
        System.out.println("  config <key> [<value>]");
        System.out.println("      Get or set repository configuration values.");
        System.out.println("      Available keys: authorName, authorEmail");
        System.out.println("      No value: print current value");
        System.out.println("      With value: set the configuration");
        System.out.println();
        System.out.println("  remote [add <name> <url> | remove <name> | -v]");
        System.out.println("      Manage remote repositories.");
        System.out.println("      No args: list remote names");
        System.out.println("      add <name> <url>: add a new remote");
        System.out.println("      remove <name>: remove a remote");
        System.out.println("      -v: verbose listing with URLs");
        System.out.println();
        System.out.println("  push [-u] [<remote>] [<branch>]");
        System.out.println("      Push commits to a remote repository.");
        System.out.println("      -u: set upstream tracking");
        System.out.println("      Defaults to origin and current branch");
        System.out.println();
        System.out.println("  login [--host <url>]");
        System.out.println("      Login to SnapHub to enable push/clone from private repos.");
        System.out.println("      --host: SnapHub URL (default: https://snaphub-orcin.vercel.app)");
        System.out.println();
        System.out.println("  logout");
        System.out.println("      Logout from SnapHub.");
        System.out.println();
        System.out.println("EXAMPLES:");
        System.out.println();
        System.out.println("  # Start a new project");
        System.out.println("  mkdir myproject && cd myproject");
        System.out.println("  snap init");
        System.out.println();
        System.out.println("  # Make your first commit");
        System.out.println("  echo 'Hello World' > hello.txt");
        System.out.println("  snap add hello.txt");
        System.out.println("  snap commit -m 'Initial commit'");
        System.out.println();
        System.out.println("  # Push to SnapHub");
        System.out.println("  snap login");
        System.out.println("  snap remote add origin https://snaphub-orcin.vercel.app/api/git/yourname/repo");
        System.out.println("  snap push -u origin master");
        System.out.println();
        System.out.println("  # Clone from SnapHub");
        System.out.println("  snap clone https://snaphub-orcin.vercel.app/api/git/yourname/repo");
        System.out.println();
        System.out.println("Happy version controlling!");
    }
}
