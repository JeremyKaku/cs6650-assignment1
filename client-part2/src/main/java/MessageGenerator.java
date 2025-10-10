import java.time.Instant;
import java.util.Random;
import java.util.concurrent.BlockingQueue;

public class MessageGenerator implements Runnable {

  private final BlockingQueue<Message> queue;
  private final int messagesToGenerate;
  private final String[] messagePool;
  private final Random random = new Random();

  public MessageGenerator(BlockingQueue<Message> queue, int messagesToGenerate) {
    this.queue = queue;
    this.messagesToGenerate = messagesToGenerate;
    this.messagePool = new String[]{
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
  }

  @Override
  public void run() {
    try {
      for (int i = 0; i < messagesToGenerate; i++) {
        Message msg = new Message();
        int userId = 1 + random.nextInt(100000);
        msg.userId = String.valueOf(userId);
        msg.username = "user" + userId;
        msg.message = messagePool[random.nextInt(messagePool.length)];
        msg.roomId = String.valueOf(1 + random.nextInt(20));

        int p = random.nextInt(100);
        if (p < 90) msg.messageType = "TEXT";
        else if (p < 95) msg.messageType = "JOIN";
        else msg.messageType = "LEAVE";

        msg.timestamp = Instant.now().toString();
        queue.put(msg); // thread-safe
      }
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
    }
  }
}
