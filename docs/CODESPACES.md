# Run the Event Ticketing website in GitHub Codespaces

This guide starts the project inside a Codespace and opens the website in your browser.

## 1. Open the repository in a Codespace

On GitHub, open the repository, select **Code → Codespaces**, and create or open a Codespace. In the Codespaces editor, open **Terminal → New Terminal**.

## 2. Check the required tools

Run:

```bash
java -version
mvn -version
python3 --version
```

The project requires Java 17 or newer, Maven 3.9 or newer, and Python 3. If a command is not found or reports an older version, install or select the required toolchain in the Codespace before continuing.

## 3. Create the local environment file

From the repository root, run this once:

```bash
python3 scripts/setup_env.py
```

The script creates a local `.env` file with the practice administrator password. Keep that password private; do not commit `.env` to Git.

## 4. Start the website

Run:

```bash
bash scripts/run-web.sh
```

Keep this terminal open while using the website. The server listens on port **8080**.

## 5. Open the forwarded port

In the Codespaces editor, open the **Ports** tab. Find port **8080** and select **Open in Browser**. If the port is not listed yet, wait a few seconds for the server to start.

The site is available at the forwarded Codespaces URL. Sign in as `admin` using the password stored in `.env`, or select **Create account** to register a customer account.

## Stop or restart the website

Press **Ctrl+C** in the terminal to stop the server. To start it again, run:

```bash
bash scripts/run-web.sh
```

You do not need to run `setup_env.py` again unless you intentionally want to recreate the local environment file.

## Run the checks

To run the automated tests, architecture rules, and coverage gate:

```bash
mvn verify
```

To check the course deliverables:

```bash
bash scripts/check-deliverables.sh
```

## Troubleshooting

- **Port 8080 is not visible:** confirm the server is still running, then refresh the Ports tab.
- **The page does not open:** use the forwarded URL from the Ports tab rather than `localhost` on your own computer.
- **The admin password is unknown:** read the local `.env` file in the Codespace terminal. Never paste its contents into a public issue or commit it.
- **The server is already running:** stop the previous process with **Ctrl+C** before starting it again.
