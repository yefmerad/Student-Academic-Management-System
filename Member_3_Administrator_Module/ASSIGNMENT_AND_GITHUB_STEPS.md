# Member 3 Administrator Module

## Assigned work
This folder contains only the files assigned to this member, preserving their original paths under `src/`.

## GitHub workflow
1. One coordinator creates the shared GitHub repository and pushes the complete original SAMS project to `main`.
2. Clone that repository (do not create a separate unrelated project).
3. Create your assigned branch: `git switch -c feature/admin-module`
4. Copy the contents of this folder into the root of your cloned SAMS repository, keeping the folder structure.
5. Review the changes and test with the group before committing.
6. Commit and push only your assigned files:

```bash
git add src/
git status
git commit -m "Describe your actual contribution"
git push -u origin feature/admin-module
```
7. Open a Pull Request from your branch into `main`. Do not merge until the coordinator reviews it.

## Important
- These are source-file assignments, not five standalone runnable projects. Classes depend on other members' classes.
- Do not replace the entire repository with this partial folder. Copy its contents into the shared full project.
- Coordinate changes to shared classes and method signatures before editing them.
- Do not commit `target/`, `.class` files, personal credentials, or real student data.
- Make commits only for work you actually reviewed or completed; do not claim another member's work.
