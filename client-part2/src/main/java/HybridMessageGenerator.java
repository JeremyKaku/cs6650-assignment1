import java.time.Instant;
import java.util.Random;
import java.util.concurrent.BlockingQueue;

/**
 * Hybrid Approach: Stream-based generation with ordering guarantee
 *
 * Tradeoffs:
 * + Memory efficient (generates on-the-fly)
 * + Guarantees ordering within user sessions
 * + Fast generation
 * + Realistic distribution across rooms
 * - Slightly more complex than random
 * + Best of both worlds
 *
 * Strategy:
 * - Generate messages in batches per user
 * - Each batch: JOIN -> N TEXT messages -> LEAVE
 * - Multiple users can be interleaved across rooms
 */
public class HybridMessageGenerator implements Runnable {

  private final BlockingQueue<Message> queue;
  private final int messagesToGenerate;
  private final Random random = new Random();

  private static final int TEXT_MESSAGES_PER_USER = 18; // Each user sends 18 TEXT messages
  // Total per user: 1 JOIN + 18 TEXT + 1 LEAVE = 20 messages

  private final String[] messagePool = {
      "Hello everyone!", "What's up?", "How's it going?", "Good morning!", "Have a nice day!",
      "Let's go!", "Anyone here?", "Great work!", "See you!", "Bye!",
      "This is awesome!", "LOL", "Testing message", "Chatflow rocks!", "Happy coding!",
      "Anyone online?", "Checking in!", "How are you?", "Nice to meet you!", "Welcome!",
      "Thanks a lot!", "Appreciate it!", "Sounds good!", "Perfect!", "Agreed!",
      "Let me know!", "Keep me posted!", "Got it!", "Understood!", "Will do!",
      "On my way!", "Be right back!", "Catch you later!", "Talk soon!", "Take care!",
      "Awesome job!", "Well done!", "Congratulations!", "Good luck!", "Best wishes!",
      "Interesting!", "Tell me more!", "Really?", "No way!", "That's cool!",
      "I agree!", "Makes sense!", "Exactly!", "For sure!", "Absolutely!",
      "My thoughts exactly!", "Couldn't agree more!", "You got it!", "Right on!", "Indeed!"
  };

  public HybridMessageGenerator(BlockingQueue<Message> queue, int messagesToGenerate) {
    this.queue = queue;
    this.messagesToGenerate = messagesToGenerate;
  }

  @Override
  public void run() {
    try {
      int messagesGenerated = 0;
      int userId = 1;
      int sessionsGenerated = 0;

      while (messagesGenerated < messagesToGenerate) {
        // Each user session: JOIN + TEXT messages + LEAVE
        int sessionSize = 1 + TEXT_MESSAGES_PER_USER + 1; // 20 messages

        // Check if we have room for a complete session
        int remaining = messagesToGenerate - messagesGenerated;
        if (remaining < 3) break; // Need at least JOIN + 1 TEXT + LEAVE

        // Adjust if not enough room for full session
        int textCount = TEXT_MESSAGES_PER_USER;
        if (remaining < sessionSize) {
          textCount = remaining - 2; // Reserve for JOIN and LEAVE
        }

        // Generate this user's session
        String username = "user" + userId;
        String roomId = String.valueOf(1 + random.nextInt(20));

        // 1. JOIN
        queue.put(createMessage(String.valueOf(userId), username, roomId, "JOIN",
            username + " joined room " + roomId));
        messagesGenerated++;

        // 2. TEXT messages
        for (int i = 0; i < textCount; i++) {
          queue.put(createMessage(String.valueOf(userId), username, roomId, "TEXT",
              messagePool[random.nextInt(messagePool.length)]));
          messagesGenerated++;
        }

        // 3. LEAVE
        queue.put(createMessage(String.valueOf(userId), username, roomId, "LEAVE",
            username + " left room " + roomId));
        messagesGenerated++;

        userId++;
        sessionsGenerated++;

        // Progress update
        if (sessionsGenerated % 1000 == 0) {
          System.out.println("Generated " + sessionsGenerated + " sessions (" +
              messagesGenerated + " messages)");
        }
      }

      System.out.println("Message generation complete:");
      System.out.println("  Total sessions: " + sessionsGenerated);
      System.out.println("  Total messages: " + messagesGenerated);
      System.out.println("  Avg messages per session: " +
          (messagesGenerated / (double) sessionsGenerated));

    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      System.err.println("Message generation interrupted");
    }
  }

  private Message createMessage(String userId, String username, String roomId,
      String messageType, String messageText) {
    Message msg = new Message();
    msg.userId = userId;
    msg.username = username;
    msg.roomId = roomId;
    msg.messageType = messageType;
    msg.message = messageText;
    msg.timestamp = Instant.now().toString();
    return msg;
  }
}