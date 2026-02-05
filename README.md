# Snap

Snap is an educational implementation of Git which was created as a side project to have my own version control system to use and understand how version control works under the hood.

**[Explore the Web UI (SnapHub)](https://snaphub-orcin.vercel.app)**

## Features

Snap provides a robust subset of Git's most powerful features:

- **Core Workflow**: Initialize repositories, stage files, and create persistent snapshots (commits).
- **Branch Management**: Create, list, and switch between branches seamlessly.
- **Inspection**: View detailed repository status, commit history logs, and line-by-line diffs.
- **Recovery**: Restore specific files to their last committed state.
- **Cloud Integration**: Full SnapHub support including authentication (login/logout), clone, and push.

## Quick Start

Get your project under version control in seconds:

```bash
# Initialize a new repository
snap init

# Stage your files
snap add .

# Create your first commit
snap commit -m "Initial commit"

# Check your progress
snap status
snap log

```

## Installation and Building

### Prerequisites

- **JDK 11** or higher
- **Git** (optional, for cloning the source)

### Build from Source

```bash
# 1. Compile the source code
javac -d out \
    src/com/snap/util/*.java \
    src/com/snap/objects/*.java \
    src/com/snap/core/*.java \
    src/com/snap/commands/*.java \
    src/com/snap/Snap.java

# 2. Package into an executable JAR
jar cfe snap.jar com.snap.Snap -C out .

# 3. Make the wrapper executable
chmod +x snap

```

### Global Access

To use snap from any directory, add it to your path:

```bash
# Add to .bashrc or .zshrc
export PATH="$PATH:/path/to/snap/directory"

# OR use an alias
alias snap="java -jar /path/to/snap/snap.jar"

```

## Working with SnapHub

Snap integrates with **SnapHub**, a centralized web platform for hosting your Snap repositories.

| Task               | Command                        |
| ------------------ | ------------------------------ |
| **Authentication** | `snap login` / `snap logout`   |
| **Connect Remote** | `snap remote add origin <url>` |
| **Upload Code**    | `snap push -u origin master`   |
| **Download Repo**  | `snap clone <url>`             |

## Command Reference

| Command                | Description                                          |
| ---------------------- | ---------------------------------------------------- |
| `snap init`            | Initialize a new Snap repository metadata.           |
| `snap add <files>`     | Add file contents to the staging area (Index).       |
| `snap commit -m "msg"` | Save the staged snapshot to the permanent history.   |
| `snap status`          | Show the working tree status (tracked vs untracked). |
| `snap log`             | Display the commit history for the current branch.   |
| `snap branch`          | List all local branches.                             |
| `snap checkout <name>` | Switch the working directory to a different branch.  |
| `snap diff`            | View changes between the working tree and the index. |
| `snap restore <file>`  | Discard changes in the working directory.            |
| `snap remote`          | Manage tracked remote repositories.                  |
| `snap push`            | Update remote refs along with associated objects.    |
| `snap clone <url>`     | Clone a repository into a new directory.             |
| `snap help`            | View detailed help for all commands.                 |

## Architecture

Snap follows the same object model as Git:

- **Blobs**: Store file content.
- **Trees**: Store directory structures and file names.
- **Commits**: Store snapshots with metadata (author, message, timestamp).
- **Refs**: Pointers to specific commit hashes (Branches).

## License

This project is licensed under the **MIT License**. Feel free to use, modify, and distribute it for educational purposes.
