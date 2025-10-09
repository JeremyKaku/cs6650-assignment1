package com.chatflow.server.websocket;


import com.chatflow.server.models.ChatMessage;
import com.chatflow.server.utils.ValidationUtils;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;


/**
 * WebSocket handler for chat rooms.
 * Handles incoming messages, validation, and echo responses.
 */
@Component
public class ChatWebSocketHandler extends TextWebSocketHandler {

  private static final Logger logger = LoggerFactory.getLogger(ChatWebSocketHandler.class);
  private final ObjectMapper mapper = new ObjectMapper();

  // roomId -> (sessionId -> WebSocketSession)
  private final Map<String, Map<String, WebSocketSession>> rooms = new ConcurrentHashMap<>();

  /**
   * Called when a new WebSocket connection is established.
   */
  @Override
  public void afterConnectionEstablished(WebSocketSession session) {
    String roomId = extractRoomIdFromSession(session);
    rooms.computeIfAbsent(roomId, k -> new ConcurrentHashMap<>()).put(session.getId(), session);
    logger.info("Session {} connected to room {}", session.getId(), roomId);
  }

  /**
   * Handles text messages sent by a client.
   * Validates message structure and echoes back with server timestamp and status.
   */
  @Override
  protected void handleTextMessage(WebSocketSession session, TextMessage message) {
    String payload = message.getPayload();
    ChatMessage msg;

    // Parse JSON payload
    try {
      msg = mapper.readValue(payload, ChatMessage.class);
    } catch (Exception e) {
      sendError(session, "INVALID_JSON", "Malformed JSON payload");
      logger.warn("Invalid JSON from session {}: {}", session.getId(), payload);
      return;
    }

    // Validate message fields
    String validationError = ValidationUtils.validate(msg);
    if (validationError != null) {
      sendError(session, "VALIDATION_ERROR", validationError);
      logger.warn("Validation failed for session {}: {}", session.getId(), validationError);
      return;
    }

    // Add server metadata
    msg.setServerTimestamp(Instant.now().toString());
    msg.setStatus("OK");

    // Echo message to sender
    try {
      String response = mapper.writeValueAsString(msg);
      session.sendMessage(new TextMessage(response));
    } catch (Exception e) {
      logger.error("Failed to send message back to session {}: {}", session.getId(), e.getMessage());
      sendError(session, "SEND_ERROR", "Internal server error");
    }
  }

  /**
   * Sends an error message to the client.
   */
  private void sendError(WebSocketSession session, String code, String message) {
    try {
      ChatMessage err = new ChatMessage();
      err.setStatus("ERROR");
      err.setErrorCode(code);
      err.setErrorMessage(message);
      err.setServerTimestamp(Instant.now().toString());
      String errorJson = mapper.writeValueAsString(err);
      session.sendMessage(new TextMessage(errorJson));
    } catch (Exception ex) {
      logger.error("Failed to send error response to session {}: {}", session.getId(), ex.getMessage());
    }
  }

  /**
   * Called when a WebSocket connection is closed.
   */
  @Override
  public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
    String roomId = extractRoomIdFromSession(session);
    Map<String, WebSocketSession> roomSessions = rooms.get(roomId);

    if (roomSessions != null) {
      roomSessions.remove(session.getId());
      if (roomSessions.isEmpty()) {
        rooms.remove(roomId);
      }
    }

    logger.info("Session {} disconnected from room {} (code: {}, reason: {})",
        session.getId(), roomId, status.getCode(), status.getReason());
  }

  /**
   * Helper to safely extract roomId from the WebSocket session URI.
   */
  private String extractRoomIdFromSession(WebSocketSession session) {
    if (session == null || session.getUri() == null) {
      return "unknown";
    }
    String path = session.getUri().getPath(); // e.g. "/chat/1"
    if (path == null || path.isEmpty()) {
      return "unknown";
    }
    String[] parts = path.split("/");
    return parts.length > 0 ? parts[parts.length - 1] : "unknown";
  }
}