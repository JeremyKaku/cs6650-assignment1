public class MessageRecord {
  public long sendTimestamp;
  public long ackTimestamp;
  public double latencyMs;
  public String messageType;
  public int statusCode;
  public String roomId;

  public MessageRecord(long sendTimestampNano, long ackTimestampNano, String messageType, int statusCode, String roomId) {
    // Store epoch milliseconds for timestamp
    this.sendTimestamp = sendTimestampNano / 1_000_000;
    this.ackTimestamp = ackTimestampNano / 1_000_000;
    // Calculate latency in milliseconds with decimal precision
    this.latencyMs = (ackTimestampNano - sendTimestampNano) / 1_000_000.0;
    this.messageType = messageType;
    this.statusCode = statusCode;
    this.roomId = roomId;
  }

  public String toCSV() {
    return String.format("%d,%s,%.3f,%d,%s", sendTimestamp, messageType, latencyMs, statusCode, roomId);
  }
}
