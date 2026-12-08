# Project artifacts

Store temporary and auxiliary files under the repository's git-ignored `.artifacts/` directory. This includes concept images, exports, drafts, scratch scripts and logs. Make requested changes to the game and project configuration in their normal locations.

Keep every image included in the game design document in `GDD/` alongside `index.html`. Use relative image paths in the HTML. Never store GDD images in `.artifacts/`. If a concept is selected for the GDD, move it into `GDD/` and update its saved path in the prompt log.

Organize artifacts by task or deliverable, for example `.artifacts/concepts/crank-the-keep/` or `.artifacts/verification/android/`. Use descriptive filenames. Put short-lived working files in a task-specific directory under `.artifacts/_working/` and place the finished deliverables in their own directories.

If a tool saves an output elsewhere, move it to the appropriate project or artifact directory. Keep the folder clean by routinely deleting temporary files, superseded drafts, and other files that are no longer needed. Preserve deliverables the user wants to keep.

Tell the user what artifact files were created, moved, or deleted and where they are.

# Image generation prompts

Keep one entry per retained generated image in `GDD/imagegen-prompts.txt`. Skip discarded drafts and remove an image’s entry if the image is deleted.

Start each entry with `Image: <filename>` using the actual output filename, including its extension. Record the saved path, any reference or input images, and the exact prompt sent to the image generator. Update the filename and path when an image is renamed or moved.
