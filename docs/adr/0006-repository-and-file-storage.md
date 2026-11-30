# ADR-0006: Repository interface with memory and file implementations

Status: accepted · Date: milestone M4

## Context
The services need to save events, bookings, tickets and promo codes. The first version keeps them in memory; the final version must keep data across restarts, switchable without changing a service.

## Options
* (A) SQLite through JDBC.
* (B) Files with Java serialization behind the same `Repository<T>` interface.
* (C) A JSON file per kind, written by hand.

## Decision
(B). It needs no library and no native driver, so every test runs anywhere (no database in the tests, as the brief requires). `FileRepository` reads and writes one file per kind and replaces it atomically through a temporary file. Entities are `Serializable`. `--storage=memory|file` is the only switch.

## Consequences
* `RepositoryContractTest` runs the same checks on both implementations; `StorageSwapTest` runs a whole purchase on both and restarts over the same folder.
* A file repository returns a copy on every read, so a service must `save` after changing an object. The in-memory one returns the same object. Tests on both catch a forgotten `save`.
* Serialization ties the file format to the class layout. This is acceptable for a course project; a real system would use SQL or JSON with versions (listed in `LIMITATIONS.md`).
* Every call reads the whole file. For hundreds of records this is fast; for hundreds of thousands it is not.

Register row: 15. Tests: `RepositoryContractTest`, `StorageSwapTest`.
