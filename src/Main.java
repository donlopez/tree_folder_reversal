/*
 Module 1: Directory Tree
 Author: Julio Lopez
 Course: <Course name/code>
 JDK: 17 (or 21)    Date: Aug 31, 2025

 Description:
   Reads a folder path, builds a tree of FolderNode (name, direct file count,
   direct size, children) via recursion, and prints the hierarchy using a
   recursive ASCII printer. Also computes recursive totals (this folder + all
   descendants). Saves an ASCII tree to tree.txt.

 Usage:
   Run in IntelliJ and enter a path at the prompt,
   or pass a path as a program argument (quotes if it has spaces).
*/

import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Scanner;

/**
 * Entry point for the Directory Tree assignment.
 * <p>
 * This program:
 * <ul>
 *   <li>Reads a folder path from user input (or program args).</li>
 *   <li>Recursively scans subfolders to build a tree of {@link Main.FolderNode}.</li>
 *   <li>Prints the hierarchy using an ASCII tree with indentation/branches.</li>
 *   <li>Saves the ASCII output to {@code tree.txt} in the working directory.</li>
 * </ul>
 * Recursion is used in both scanning ({@link DirectoryTreeBuilder#scanFolder(Path)})
 * and printing ({@link TreePrinter#printAscii(FolderNode)}).
 */
public class Main {

    /**
     * Node representing a single folder in the file system tree.
     * Stores direct-file counts/sizes and aggregates recursive totals after children are scanned.
     */
    static class FolderNode {
        /** Folder name (last path element) or full path string if none. */
        final String name;
        /** Absolute or relative folder path as scanned. */
        final Path path;

        /** Number of files directly inside this folder (non-recursive). */
        int fileCountDirect = 0;
        /** Total size (bytes) of files directly inside this folder (non-recursive). */
        long totalSizeDirectBytes = 0;

        /** Number of files in this folder and all descendants (recursive). */
        int fileCountRecursive = 0;
        /** Total size (bytes) in this folder and all descendants (recursive). */
        long totalSizeRecursiveBytes = 0;

        /** Child folders. */
        final List<FolderNode> children = new ArrayList<>();

        /**
         * Constructs a node for the given directory path.
         * @param path directory path
         */
        FolderNode(Path path) {
            this.path = path;
            Path fileName = path.getFileName();
            this.name = (fileName == null) ? path.toString() : fileName.toString();
        }
    }

    /**
     * Utility to build a {@link FolderNode} tree by recursively scanning the file system.
     * <p>Permissions or IO errors are handled gracefully; unreadable entries are skipped.</p>
     */
    static class DirectoryTreeBuilder {
        /** Set to true to skip hidden/dot-prefixed entries like ".git" and ".idea". */
        private static final boolean SKIP_DOT_PREFIX = true;

        /**
         * Builds the folder tree starting at {@code root}.
         * @param root root directory to scan
         * @return the root {@link FolderNode}
         * @throws IllegalArgumentException if {@code root} is not a directory
         */
        static FolderNode build(Path root) {
            if (!Files.isDirectory(root)) {
                throw new IllegalArgumentException("Not a directory: " + root.toAbsolutePath());
            }
            return scanFolder(root);
        }

        /**
         * Recursively scans a directory and returns a populated {@link FolderNode}.
         * <p>
         * - Counts direct files and their sizes.<br>
         * - Recurses into child directories to build {@link FolderNode#children}.<br>
         * - Aggregates recursive totals after children are scanned.
         * </p>
         * @param dir directory to scan
         * @return populated node for {@code dir}
         */
        private static FolderNode scanFolder(Path dir) {
            FolderNode node = new FolderNode(dir);

            try (DirectoryStream<Path> stream = Files.newDirectoryStream(dir)) {
                for (Path child : stream) {
                    String baseName = (child.getFileName() == null)
                            ? child.toString()
                            : child.getFileName().toString();

                    if (SKIP_DOT_PREFIX && baseName.startsWith(".")) {
                        continue; // skip .git, .idea, etc.
                    }

                    try {
                        // Do NOT follow symlinks to avoid loops
                        if (Files.isDirectory(child, LinkOption.NOFOLLOW_LINKS)) {
                            FolderNode childNode = scanFolder(child); // recursion (scan)
                            node.children.add(childNode);
                        } else if (Files.isRegularFile(child, LinkOption.NOFOLLOW_LINKS)) {
                            node.fileCountDirect++;
                            try {
                                node.totalSizeDirectBytes += Files.size(child);
                            } catch (IOException ignored) {
                                // Can't read size? Count the file but skip size.
                            }
                        }
                    } catch (SecurityException ex) {
                        System.err.println("⚠️  Skipping (no permission): " + child.toAbsolutePath());
                    }
                }
            } catch (SecurityException | IOException ex) {
                System.err.println("⚠️  Access denied or IO error: " + dir.toAbsolutePath());
                // Return node as-is; parent will still print it with whatever we could gather.
            }

            // Sort children alphabetically (case-insensitive) for stable output.
            node.children.sort(Comparator.comparing(a -> a.name.toLowerCase()));

            // Compute recursive totals (post-order aggregation).
            node.fileCountRecursive = node.fileCountDirect;
            node.totalSizeRecursiveBytes = node.totalSizeDirectBytes;
            for (FolderNode c : node.children) {
                node.fileCountRecursive += c.fileCountRecursive;
                node.totalSizeRecursiveBytes += c.totalSizeRecursiveBytes;
            }

            return node;
        }
    }

    /**
     * Pretty-printer for {@link FolderNode} trees.
     * Provides console printing and file output in ASCII tree format (├── / └──).
     */
    static class TreePrinter {

        /**
         * Prints the tree to the console in ASCII format, including direct and recursive totals.
         * @param node root node to print
         */
        static void printAscii(FolderNode node) {
            printAscii(node, "", true);
        }

        /**
         * Recursive helper that draws branches and indentation.
         * @param node   current node
         * @param prefix indentation prefix (accumulates per depth)
         * @param isLast whether this node is the last child of its parent
         */
        private static void printAscii(FolderNode node, String prefix, boolean isLast) {
            System.out.printf(
                    "%s%s%s (files:%d | all:%d, size:%s | all:%s)%n",
                    prefix,
                    isLast ? "└── " : "├── ",
                    node.name,
                    node.fileCountDirect,
                    node.fileCountRecursive,
                    humanSize(node.totalSizeDirectBytes),
                    humanSize(node.totalSizeRecursiveBytes)
            );

            for (int i = 0; i < node.children.size(); i++) {
                boolean last = (i == node.children.size() - 1);
                printAscii(node.children.get(i), prefix + (isLast ? "    " : "│   "), last);
            }
        }

        /**
         * Writes the tree to a text file in ASCII format, including direct and recursive totals.
         * @param node    root node to print
         * @param outFile destination file path (e.g., {@code Paths.get("tree.txt")})
         * @throws IOException if the file cannot be written
         */
        static void printAsciiToFile(FolderNode node, Path outFile) throws IOException {
            try (PrintWriter out = new PrintWriter(Files.newBufferedWriter(outFile))) {
                printAsciiToWriter(node, out, "", true);
            }
        }

        /**
         * Recursive writer that mirrors {@link #printAscii(FolderNode)} but targets a {@link PrintWriter}.
         * @param node   current node
         * @param out    writer to receive output
         * @param prefix indentation prefix (accumulates per depth)
         * @param isLast whether this node is the last child of its parent
         */
        private static void printAsciiToWriter(FolderNode node, PrintWriter out, String prefix, boolean isLast) {
            out.printf(
                    "%s%s%s (files:%d | all:%d, size:%s | all:%s)%n",
                    prefix,
                    isLast ? "└── " : "├── ",
                    node.name,
                    node.fileCountDirect,
                    node.fileCountRecursive,
                    humanSize(node.totalSizeDirectBytes),
                    humanSize(node.totalSizeRecursiveBytes)
            );

            for (int i = 0; i < node.children.size(); i++) {
                boolean last = (i == node.children.size() - 1);
                printAsciiToWriter(node.children.get(i), out, prefix + (isLast ? "    " : "│   "), last);
            }
        }

        /**
         * Converts a byte count to a human-readable string (KB, MB, GB, ...).
         * @param bytes number of bytes
         * @return human-readable size, e.g., {@code "1.23 MB"}
         */
        public static String humanSize(long bytes) {
            if (bytes < 1024) return bytes + " B";
            double val = bytes;
            String[] units = {"KB", "MB", "GB", "TB", "PB"};
            int i = 0;
            while (val >= 1024 && i < units.length - 1) {
                val /= 1024.0;
                i++;
            }
            return String.format("%.2f %s", val, units[i]);
        }
    }

    /**
     * Summary aggregates across the entire scanned subtree.
     * <p>Counts each file exactly once (in its direct parent folder).</p>
     */
    static class Summary {
        /** Total number of directories (nodes) in the tree. */
        int totalDirs = 0;
        /** Total number of files across all directories (non-recursive per node; aggregated here). */
        int totalFiles = 0;
        /** Total size (bytes) of all files (each counted once). */
        long totalBytes = 0;
    }

    /**
     * Computes a {@link Summary} for the tree rooted at {@code node}.
     * @param node root node
     * @return summary aggregates
     */
    static Summary summarize(FolderNode node) {
        Summary s = new Summary();
        accumulate(node, s);
        return s;
    }

    /**
     * Recursive helper to accumulate summary values.
     * @param node current node
     * @param s    running summary
     */
    private static void accumulate(FolderNode node, Summary s) {
        s.totalDirs++;
        s.totalFiles += node.fileCountDirect;        // counts each file once (in its parent folder)
        s.totalBytes += node.totalSizeDirectBytes;   // sums sizes of all files exactly once
        for (FolderNode child : node.children) {
            accumulate(child, s);
        }
    }

    /**
     * Program entry point.
     * <p>Builds the tree, prints it to console, saves to {@code tree.txt}, and prints a one-line summary.</p>
     * @param args optional first argument is a folder path to scan (quoted if it has spaces)
     */
    public static void main(String[] args) {
        try {
            Path root = readRootPath(args);
            FolderNode tree = DirectoryTreeBuilder.build(root);

            System.out.println();
            System.out.println("Directory tree for: " + root.toAbsolutePath());
            System.out.println("==================================================");
            TreePrinter.printAscii(tree); // console ASCII output

            // Save to a file for submission
            Path outFile = Paths.get("tree.txt");
            TreePrinter.printAsciiToFile(tree, outFile);
            System.out.println("==================================================");
            System.out.println("Saved tree to: " + outFile.toAbsolutePath());

            Summary s = summarize(tree);
            System.out.println("==================================================");
            System.out.printf("Summary: %d directories, %d files, %s%n",
                    s.totalDirs, s.totalFiles, TreePrinter.humanSize(s.totalBytes));
        } catch (Exception e) {
            System.err.println("Error: " + e.getMessage());
            // e.printStackTrace(); // uncomment for debugging
        }
    }

    /**
     * Reads a root folder path either from program arguments or via console prompt.
     * Defaults to the current working directory if the user presses Enter.
     * @param args command-line arguments (first arg may be a path)
     * @return resolved {@link Path} to scan
     */
    private static Path readRootPath(String[] args) {
        // 1) Prefer program arg if present
        if (args != null && args.length > 0 && !args[0].isBlank()) {
            return Paths.get(args[0].trim());
        }

        // 2) Otherwise ask the user; default to current project directory
        Path defaultPath = Paths.get(System.getProperty("user.dir"));
        Scanner sc = new Scanner(System.in);
        System.out.print("Enter folder path to scan (blank = " + defaultPath.toAbsolutePath() + "): ");
        String input = sc.nextLine().trim();

        return input.isEmpty() ? defaultPath : Paths.get(input);
    }
}
