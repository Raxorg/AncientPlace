# Project artifacts

Store every file generated while working on a prompt under the repository's git-ignored `.artifacts/` directory. This includes images, exports, drafts, scratch scripts, logs, and other temporary or auxiliary files. Make requested changes to the game and project configuration in their normal locations.

Organize artifacts by task or deliverable, for example `.artifacts/concepts/crank-the-keep/` or `.artifacts/verification/android/`. Use descriptive filenames. Put short-lived working files in a task-specific directory under `.artifacts/_working/` and place the finished deliverables in their own directories.

If a tool saves an output elsewhere, move it into the appropriate directory under `.artifacts/`. Keep the folder clean by routinely deleting temporary files, superseded drafts, and other files that are no longer needed. Preserve deliverables the user wants to keep.

Tell the user what artifact files were created, moved, or deleted and where they are.
