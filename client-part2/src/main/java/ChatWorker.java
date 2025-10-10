import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;
import org.java_websocket.client.WebSocketClient;
import org.java_websocket.handshake.ServerHandshake;

public class ChatWorker implements Runnable {
  private final BlockingQueue<Message> queue;
  private final ObjectMapper mapper = new ObjectMapper();
  private final Map<String, WebSocketClient> connectionPool = new HashMap<>();
  private final String baseUrl;
  private final int id;
  private final Integer maxMessages; // null means unlimited
  private int messagesSent = 0;
  private boolean isInitialConnection = true;

  public ChatWorker(BlockingQueue<Message> queue, String baseUrl, int id) {
    this(queue, baseUrl, id, null);
  }

  public ChatWorker(BlockingQueue<Message> queue, String baseUrl, int id, Integer maxMessages) {
    this.queue = queue;
    this.baseUrl = baseUrl;
    this.id = id;
    this.maxMessages = maxMessages;
  }

  @Override
  public void run() {
    connect();

    while (true) {
      // Check if we've reached the message limit for the warm-up phase
      if (maxMessages != null && messagesSent >= maxMessages) {
        break;
      }

      try {
        Message msg = queue.poll(2, TimeUnit.SECONDS);
        if (msg == null) break;

        String json = mapper.writeValueAsString(msg);
        long sendTime = System.currentTimeMillis();
        boolean success = sendWithRetry(json, msg.roomId, msg.messageType);
        long ackTime = System.currentTimeMillis();

        if (success) {
          messagesSent++;
          MetricsCollector.recordMessage(sendTime, ackTime, msg.messageType, 200, msg.roomId);
        } else {
          MetricsCollector.recordMessage(sendTime, ackTime, msg.messageType, 500, msg.roomId);
        }
      } catch (Exception e) {
        System.err.println("Worker " + id + " failed: " + e.getMessage());
      }
    }

    close();
  }

  private void connect() {
    // Connections will be established per roomId dynamically
    if (isInitialConnection) {
      MetricsCollector.incrementConnection();
      isInitialConnection = false;
    }
  }

  private WebSocketClient getOrCreateConnection(String roomId) throws Exception {
    // Check if we have a valid connection for this room
    WebSocketClient conn = connectionPool.get(roomId);

    if (conn != null && conn.isOpen()) {
      return conn;
    }

    // Need to create a new connection
    if (isInitialConnection) {
      MetricsCollector.incrementConnection();
      isInitialConnection = false;
    } else {
      MetricsCollector.incrementReconnection();
    }

    WebSocketClient newClient = new WebSocketClient(new URI(baseUrl + "/chat/" + roomId)) {
      @Override
      public void onOpen(ServerHandshake handshake) {
        // Connection successful
      }

      @Override
      public void onMessage(String message) {}

      @Override
      public void onClose(int code, String reason, boolean remote) {
        // Remove from the pool on close
        connectionPool.remove(roomId);
      }

      @Override
      public void onError(Exception ex) {
        // Silently handle errors - will retry
      }
    };

    // Reduced timeout for faster connection
    newClient.connectBlocking(2, TimeUnit.SECONDS);
    connectionPool.put(roomId, newClient);
    return newClient;
  }

  private boolean sendWithRetry(String msg, String roomId, String messageType) {
    int attempts = 0;
    Exception lastException = null;

    while (attempts < 5) {
      try {
        WebSocketClient conn = getOrCreateConnection(roomId);
        conn.send(msg);
        MetricsCollector.incrementSuccess();
        return true;

      } catch (Exception e) {
        lastException = e;
        attempts++;

        // Remove failed connection from pool
        connectionPool.remove(roomId);

        // Exponential backoff (shorter delays for faster retry)
        if (attempts < 5) {
          try {
            TimeUnit.MILLISECONDS.sleep((long) Math.pow(2, attempts) * 50);
          } catch (InterruptedException ignored) {
            Thread.currentThread().interrupt();
            break;
          }
        }
      }
    }

    // Only count as failure after all retries exhausted
    MetricsCollector.incrementFailure();
    System.err.println("Worker " + id + " failed to send after 5 retries: " +
        (lastException != null ? lastException.getMessage() : "unknown error"));
    return false;
  }

  private void close() {
    // Close all connections in the pool
    // Create a copy to avoid ConcurrentModificationException when onClose callback removes entries
    for (WebSocketClient conn : connectionPool.values().toArray(new WebSocketClient[0])) {
      if (conn != null) {
        try {
          conn.closeBlocking();
        } catch (InterruptedException ignored) {
          Thread.currentThread().interrupt();
        }
      }
    }
    connectionPool.clear();
  }
}
