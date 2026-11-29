# Student Academic Management System (SAMS)

**Course:** CS 2010 – Object-Oriented Programming  
**Section:** A  
**Milestone:** Core foundation (starter project)

SAMS is a Java desktop application intended to help an educational institution manage student and academic records.

## Current contents

- The 12 model classes supplied in the team's `model.zip`, placed in the matching `sams.model` package directory.
- A proposed package layout for service, storage, UI, exception, and utility code.
- A team work-allocation and implementation checklist in `docs/`.

**Important:** Empty package folders are placeholders. Student/course services, authentication, persistence, GUI, and tests have not been implemented in this starter. Do not describe them as completed in the progress report until your team implements and tests them.

## Requirements

- JDK 17 or later
- Git

## Compile the existing model classes

From the repository root:

```bash
mkdir -p out
javac -d out src/sams/model/*.java
```

On Windows PowerShell:

```powershell
New-Item -ItemType Directory -Force out
javac -d out src/sams/model/*.java
```

## Suggested next implementation order

1. Review and test the existing model classes.
2. Agree on service method contracts in `docs/IMPLEMENTATION_PLAN.md`.
3. Implement student and course management.
4. Implement authentication and file persistence.
5. Add a small GUI only after the services work.
6. Test, document, and capture screenshots of the real running application.

## Contribution policy

Each member should implement, understand, test, and commit their own assigned work using their own GitHub account. The course project guide prohibits submitting AI-generated code as the team's own work. Use this starter and the planning documents as learning and coordination materials, and follow the instructor's rules for permitted assistance.

# Student-Academic-Management-System
Java-based Student Academic Management System developed for CS 2010 Object-Oriented Programming, Section A.
