import java.util.concurrent.atomic.AtomicInteger;

public class MetricsCollector {
  // Message tracking
  private static final AtomicInteger successCount = new AtomicInteger();
  private static final AtomicInteger failureCount = new AtomicInteger();

  // Connection tracking
  private static final AtomicInteger totalConnections = new AtomicInteger();
  private static final AtomicInteger reconnections = new AtomicInteger();

  // Phase tracking
  private static final AtomicInteger warmupSuccess = new AtomicInteger();
  private static final AtomicInteger warmupFailure = new AtomicInteger();
  private static long warmupStartTime = 0;
  private static long warmupEndTime = 0;

  private static long mainStartTime = 0;
  private static long mainEndTime = 0;

  private static final long overallStartTime = System.currentTimeMillis();
  private static volatile boolean warmupPhase = true;

  public static void startWarmup() {
    warmupStartTime = System.currentTimeMillis();
    warmupPhase = true;
  }

  public static void endWarmup() {
    warmupEndTime = System.currentTimeMillis();
  }

  public static void startMain() {
    mainStartTime = System.currentTimeMillis();
    warmupPhase = false;
  }

  public static void endMain() {
    mainEndTime = System.currentTimeMillis();
  }

  public static void incrementSuccess() {
    successCount.incrementAndGet();
    if (warmupPhase) {
      warmupSuccess.incrementAndGet();
    }
  }

  public static void incrementFailure() {
    failureCount.incrementAndGet();
    if (warmupPhase) {
      warmupFailure.incrementAndGet();
    }
  }

  public static void incrementConnection() {
    totalConnections.incrementAndGet();
  }

  public static void incrementReconnection() {
    reconnections.incrementAndGet();
  }

  public static void printSummary() {
    long totalRuntime = System.currentTimeMillis() - overallStartTime;
    double overallThroughput = successCount.get() / (totalRuntime / 1000.0);

    System.out.println("\n" + "=".repeat(60));
    System.out.println("                    PERFORMANCE METRICS");
    System.out.println("=".repeat(60));

    // Warmup Phase
    if (warmupEndTime > warmupStartTime) {
      long warmupRuntime = warmupEndTime - warmupStartTime;
      double warmupThroughput = warmupSuccess.get() / (warmupRuntime / 1000.0);
      System.out.println("\n[WARMUP PHASE - 32 threads x 1000 messages]");
      System.out.printf("  Messages Sent:  %d successful, %d failed\n",
          warmupSuccess.get(), warmupFailure.get());
      System.out.printf("  Runtime:        %.2f seconds\n", warmupRuntime / 1000.0);
      System.out.printf("  Throughput:     %.2f messages/sec\n", warmupThroughput);
    }

    // Main Phase
    if (mainEndTime > mainStartTime) {
      int mainSuccess = successCount.get() - warmupSuccess.get();
      int mainFailure = failureCount.get() - warmupFailure.get();
      long mainRuntime = mainEndTime - mainStartTime;
      double mainThroughput = mainSuccess / (mainRuntime / 1000.0);
      System.out.println("\n[MAIN PHASE - Remaining messages]");
      System.out.printf("  Messages Sent:  %d successful, %d failed\n", mainSuccess, mainFailure);
      System.out.printf("  Runtime:        %.2f seconds\n", mainRuntime / 1000.0);
      System.out.printf("  Throughput:     %.2f messages/sec\n", mainThroughput);
    }

    // Overall Statistics
    System.out.println("\n[OVERALL STATISTICS]");
    System.out.printf("  Total Messages: %d successful, %d failed\n",
        successCount.get(), failureCount.get());
    System.out.printf("  Total Runtime:  %.2f seconds\n", totalRuntime / 1000.0);
    System.out.printf("  Throughput:     %.2f messages/sec\n", overallThroughput);

    // Connection Statistics
    System.out.println("\n[CONNECTION STATISTICS]");
    System.out.printf("  Total Connections:   %d\n", totalConnections.get());
    System.out.printf("  Reconnections:       %d\n", reconnections.get());

    System.out.println("\n" + "=".repeat(60));
  }
}
