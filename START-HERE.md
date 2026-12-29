# Start here

This zip is the shared base. The four part zips contain only the files of each part and go on top of it.

## 1. The group leader, once
1. Extract this zip and create the repository from this folder (section "Create the GitHub repository" of the group guide). Step 0 is already done here, so skip that checklist.
2. Push to `main`, then create the four branches.

## 2. Each member
1. Clone the repository and switch to your branch, for example `git switch part3-analytics`.
2. Extract your part zip **into the repository folder** and accept to replace the files.
3. Read `docs/notes/PARTn.md`, open the code and test it.
4. Commit and push, then open a pull request.

## 3. Merge order into `main`
1. Part 2 and part 3, one right after the other
2. Part 1
3. Part 4

Before each pull request, run `git merge origin/main` in your branch. The base stays usable at each step, but some pages only work once the part they depend on is merged.

## IntelliJ IDEA
1. **File > Open**, choose the `pom.xml` of this folder, then **Open as Project**. All services load as modules.
2. **File > Project Structure > Project**: SDK 21.
3. Accept "Enable annotation processing" if IntelliJ asks (Lombok).
4. Start each service from its `...Application` class, or run `start-all.ps1`.
5. Angular: in the Terminal, `cd angular-front`, `npm install`, `npm start`.

## To test everything at once
Extract the base, then the four part zips, into the same new folder.
