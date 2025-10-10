#  Client(client-part2)

This project is a Java-based load testing client for the Chatflow chat server. It simulates high-throughput message traffic, collects detailed performance metrics, and generates visualizations to help analyze server behavior under load.

## Features
- Multi-threaded message generation and sending via WebSocket
- Warmup and main load phases for accurate benchmarking
- Per-message metrics: latency, type, status, room
- Connection and reconnection tracking
- CSV export of all message metrics
- Automated generation of throughput and message type distribution charts
- Detailed performance analysis (mean, median, percentiles, throughput)

## Project Structure
- `ChatClient.java`: Main entry point. Orchestrates load test phases, prints results, exports metrics, and generates charts.
- `ChatWorker.java`: Worker thread that sends messages to the server and records metrics.
- `Message.java`: Data model for chat messages.
- `MessageGenerator.java`: Generates random messages for the test.
- `MessageRecord.java`: Stores per-message metrics.
- `MetricsCollector.java`: Collects and exports metrics, tracks connections and phase timings.
- `PerformanceAnalyzer.java`: Analyzes metrics and prints statistics.
- `ThroughputVisualizer.java`: Generates charts using JFreeChart.

## Requirements
- Java 17+
- Maven

## Setup
1. Clone the repository.
2. Build the project using Maven:
   ```sh
   mvn clean package
   ```
   This will generate a fat JAR in the `target/` directory.

## Usage
Run the load tester with:
```sh
java -jar target/client-part2-1.0-SNAPSHOT-jar-with-dependencies.jar <server_base_url>
```
- `<server_base_url>`: The base URL of your Chatflow server (e.g., `ws://localhost:8080`).

The client will:
- Run a warmup phase (32 threads × 1000 messages)
- Run the main load phase (32 threads, up to 500,000 messages)
- Print summary and detailed performance metrics
- Export per-message metrics to `message_metrics.csv`
- Generate `throughput_chart.png` and `message_type_chart.png`

## Output Files
- `message_metrics.csv`: Detailed per-message metrics (timestamp, type, latency, status, room)
- `throughput_chart.png`: Throughput over time (messages/sec)
- `message_type_chart.png`: Distribution of message types

## Dependencies
Managed via Maven (`pom.xml`):
- Java-WebSocket
- Jackson Databind
- SLF4J Simple
- JFreeChart

## Extending & Customizing
- Adjust thread counts and message totals in `ChatClient.java` for different load profiles.
- Modify `MessageGenerator.java` to change message content or types.
- Add new metrics or visualizations as needed.


