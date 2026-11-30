# Known limitations (honest list)

* **One request at a time.** The JDK HTTP server runs on one thread and the services share one `SessionContext`. This keeps role switching correct and is fine for a demo, not for many simultaneous users. A real system would pass the user into each call.
* **File storage rewrites a whole file on every change** and uses Java serialization, so a class change can make old files unreadable. Good enough for a course project; use SQL or versioned JSON for a real system.
* **No HTTPS, no e-mail.** Letters go to the console or to text files in `data/outbox`. Payments are simulated.
* **Time zones:** times are shown and stored in UTC.
* **Seat map is not editable** after an event is created; a layout is a Java class.
* **No tests in a browser** are part of `mvn verify`; the web site was checked by hand and the REST API by `ApiTest`.
* **`WebServerTest` and `RequestSizeTest` open a local port** (loopback only, no outside network, no database). If a rule at your department forbids even that, delete those two classes: the rest of the suite does not need a socket.
* **ArchUnit and JaCoCo** run in `mvn verify` (and in CI); they could not be run in the environment where the code was written, so run `mvn verify` once before the first commit and fix anything it reports.
