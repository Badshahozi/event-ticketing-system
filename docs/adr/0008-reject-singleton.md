# ADR-0008: Singleton is rejected

Status: accepted · Date: pattern audit

## Context
Several objects exist once per application: the event publisher, the session context, the audit log, the services. A Singleton looks like a natural fit.

## Options
* (A) `getInstance()` on each of these classes.
* (B) Create each once in `App` and pass it through constructors.

## Decision
(B). A Singleton is a hidden global: any class can reach it, tests share its state, and two worlds in one test (memory and file, in `StorageSwapTest`) would be impossible. The brief also requires one composition root.

## Consequences
* Every class shows its dependencies in its constructor; `ArchitectureTest` can check them.
* Tests create a fresh `World` each (a few milliseconds).
* "Only one instance" is a promise of `App`, not of the class. If someone creates a second `EventPublisher`, nothing stops them; the composition root is the only place where it would make sense, and code review covers it.

Register: rejected patterns. Alternative to: nothing in the code (no Singleton exists).
