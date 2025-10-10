# cs6650-assignment1

## Overview
This repository implements a distributed **chat system** consisting of a **WebSocket server** and multiple **load testing clients** for performance analysis.

| Component | Description |
|------------|-------------|
| `/server` | Chat server implementation with REST and WebSocket endpoints. |
| `/client-part1` | Basic load testing client. |
| `/client-part2` |  Client with performance analysis. |
| `/results` | Collected test results, CSV data, and performance charts. |

## Start the Server
```bash
cd server
mvn clean package
java -jar target/server-1.0.jar
```
Server will start at:
```bash 
http://localhost:8080
````
Server will start at:
```bash
curl http://localhost:8080/health
```
Test:
```
ws:http://localhost:8080/chat/{roomId}
```
Json
```json
{
"userId": "string (1-100000)",
"username": "string (3-20 chars)",
"message": "string (1-500 chars)",
"timestamp": "ISO-8601 timestamp",
"messageType": "TEXT|JOIN|LEAVE"
}
```
## Run the Basic Client(client-part1)
local sever:
```bash
cd ../client-part1
mvn clean package
java -jar target/client-part1-1.0-SNAPSHOT-jar-with-dependencies.jar
```
Default: `ws:http://localhost:8080`

ec2:
```bash
cd ../client-part1
mvn clean package
java -jar target/client-part1-1.0-SNAPSHOT-jar-with-dependencies.jar  ws://ec2-54-190-158-156.us-west-2.compute.amazonaws.com:8080
```
Public DNS: ```ec2-54-190-158-156.us-west-2.compute.amazonaws.com```

Port: ```8080```

## Run the Performance Client(client-part2)

local sever:
```bash
cd ../client-part2
mvn clean package
java -jar target/client-part2-1.0-SNAPSHOT-jar-with-dependencies.jar
```

ec2:
```bash
cd ../client-part2
mvn clean package
java -jar target/client-part2-1.0-SNAPSHOT-jar-with-dependencies.jar  ws://ec2-54-190-158-156.us-west-2.compute.amazonaws.com:8080
```
## View Results

Output CSVs and plots are stored in:

```
results/
├── latency.csv
├── throughput.csv
└── charts/
```


