# Project artifacts

Store temporary and auxiliary files under the repository's git-ignored `.artifacts/` directory. This includes concept images, exports, drafts, scratch scripts and logs. Make requested changes to the game and project configuration in their normal locations.

Keep images for the game design document in `GDD/images/`. Use relative image paths in the HTML. Never store GDD images in `.artifacts/`. If a concept is selected for the GDD, move it into `GDD/images/` and update its saved path in the prompt log. Update the prompt log's reference paths when moving input images.

When a chat needs to save files in `.artifacts/`, create a folder directly under `.artifacts/` named after the chat and save its new artifacts there. Replace characters that are invalid in folder names with hyphens. This rule applies to new artifacts only. Organize files within the chat folder by task or deliverable and use descriptive filenames. Put short-lived files in a task-specific directory under the chat folder's `_working/` directory.

If a tool saves an output elsewhere, move it to the appropriate project or artifact directory. Keep the folder clean by routinely deleting temporary files, superseded drafts, and other files that are no longer needed. Preserve deliverables the user wants to keep.

Tell the user what artifact files were created, moved, or deleted and where they are.

# Image generation prompts

Keep one entry per retained generated image in `GDD/imagegen-prompts.txt`. Skip discarded drafts and remove an image’s entry if the image is deleted.

Start each entry with `Image: <filename>` using the actual output filename, including its extension. Record the saved path, any reference or input images, and the exact prompt sent to the image generator. Update the filename and path when an image is renamed or moved.

# Build and verification

Do not generate a desktop JAR. Use build tasks that do not package a desktop JAR when compilation is needed. Only generate a desktop JAR when the user explicitly requests one.

Skip routine smoke tests, including launching the game for a quick playthrough. Keep verification lightweight and run smoke tests only when the user explicitly requests them. The user handles milestone playtesting.
