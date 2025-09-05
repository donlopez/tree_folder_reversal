# Directory Tree Scanner (Java)

Builds a recursive tree of folders and prints an ASCII directory tree.
Each node stores folder name, **direct file count**, **direct size**, and **children**.
Also computes **recursive** counts/sizes for descendants. Saves output to `tree.txt`.

## Requirements
- Java 17 or 21
- IntelliJ IDEA (recommended)

## How to Run
**IntelliJ:** Run `Main`. When prompted, enter a folder path (or just press Enter to use the project directory).  
**Args (optional):** You can also pass the path as a program argument.

## Sample Output
Example:
````
└── project (files:2 | all:8, size:663 B | all:23.08 MB)
├── out (files:0 | all:5, size:0 B | all:13.66 MB)
└── src (files:1 | all:1, size:8.77 MB | all:8.77 MB)
````

`tree.txt` is created in the working directory.

## Notes
- Skips dot folders (like `.git`, `.idea`) by default.
- Handles permission errors gracefully and continues scanning.
- Uses recursion for both scanning and printing.
