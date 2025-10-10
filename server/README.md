# ChatFlow Server

A Spring Boot WebSocket server for real-time chat rooms, with message validation and REST health check.

## Features
- WebSocket chat rooms with room/session management
- Strict validation of incoming chat messages
- REST health check endpoint (`/health`)
- Easy configuration and extensibility

## Technologies
- Java 17+
- Spring Boot 3.5+
- WebSocket (Spring)
- Jackson (JSON serialization)
- SLF4J (logging)
- Apache Commons Lang (utilities)

## Getting Started

### Prerequisites
- Java 17 or newer
- Maven 3.8 or newer

### Build and Run
1. **Build:**
   ```sh
   mvn clean package
   ```
2. **Run the server:**
Option 1: Using Maven
   ```sh
   mvn spring-boot:run
   ```
Option 2: Using the JAR
   ```sh
   java -jar target/server-0.0.1-SNAPSHOT.ja
   ```
   The server will start on port 8080 by default.

Or Run ```ServerApplication.main()``` 

## API Endpoints

### Health Check
- `GET /health`
  - Returns `{ "status": "UP", "timestamp": "..." }`

### WebSocket Chat
- Connect to: `ws://localhost:8080/chat/{roomId}`
- Send/receive JSON messages with the following structure:
  ```json
  {
    "userId": "123",
    "username": "alice123",
    "message": "Hello!",
    "timestamp": "2025-10-10T12:34:56Z",
    "messageType": "TEXT" // or JOIN, LEAVE
  }
  ```
- Server responds with additional fields: `serverTimestamp`, `status`, `errorCode`, `errorMessage`.

## Message Validation
- `userId`: integer string, 1-100000
- `username`: 3-20 alphanumeric characters
- `message`: 1-500 characters
- `timestamp`: ISO-8601 format
- `messageType`: TEXT, JOIN, or LEAVE

## Project Structure
- `src/main/java/com/chatflow/server/` - Main source code
- `src/main/resources/` - Configuration files
- `pom.xml` - Maven build file


