# Client(client-part1)

This project is a Java-based client for load testing a chat server using WebSocket connections. It simulates multiple users sending messages to different chat rooms, measures throughput, and collects metrics for analysis.

## Features
- Multi-threaded message sending (warmup and main phases)
- Randomized message and user generation
- Metrics collection (success/failure, connection stats, timing)
- Configurable server URL and message counts

## Prerequisites
- Java 8 or higher
- Maven (for building the project)
- Internet connection (for downloading dependencies)

## Setup
1. Clone the repository or copy the project files.
2. Navigate to the project directory:
   ```sh
   cd /Users/jeremykwok/Documents/6650/cs6650-assignment1/client-part1
   ```
3. Build the project using Maven:
   ```sh
   mvn clean package
   ```
   This will generate a JAR file in the `target/` directory.

## Usage
Run the client with:
```sh
java -jar target/client-part1-1.0-SNAPSHOT-jar-with-dependencies.jar <server_base_url>
```
- `<server_base_url>`: The WebSocket server URL (e.g., `ws://localhost:8080/chat`)

### Example
```sh
java -jar target/client-part1-1.0-SNAPSHOT-jar-with-dependencies.jar ws://localhost:8080/chat
```

## Project Structure
- `ChatClient.java`: Main entry point. Orchestrates warmup and main load phases.
- `ChatWorker.java`: Worker threads that send messages to the server.
- `Message.java`: Data model for chat messages.
- `MessageGenerator.java`: Generates random messages for the queue.
- `MetricsCollector.java`: Tracks and prints metrics.

## Metrics
After execution, the client prints a summary of:
- Total messages sent
- Success and failure counts
- Connection and reconnection stats
- Timing for warmup and main phases

## Troubleshooting
- Ensure the server URL is correct and reachable.
- Check Java and Maven installation if build fails.
- Review console output for error details.

## Dependencies
Managed via Maven (`pom.xml`):

- **Java-WebSocket** ([org.java-websocket:Java-WebSocket:1.5.6](https://github.com/TooTallNate/Java-WebSocket))
  - WebSocket client implementation for Java.
- **Jackson Databind** ([com.fasterxml.jackson.core:jackson-databind:2.17.1](https://github.com/FasterXML/jackson))
  - JSON serialization/deserialization.
- **SLF4J Simple** ([org.slf4j:slf4j-simple:2.0.9](https://www.slf4j.org/))
  - Simple logging facade for Java.

---
*Generated on October 10, 2025.*
