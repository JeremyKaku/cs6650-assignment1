import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;

public class ChatClient {
  private static final int WARMUP_THREADS = 32;
  private static final int WARMUP_MESSAGES_PER_THREAD = 1000;
  private static final int TOTAL_MESSAGES = 1_000_000;
  private static final int MAIN_THREADS = 32; // Optimized for throughput

  public static void main(String[] args) throws InterruptedException {
    String baseUrl = getBaseUrl(args);
    System.out.println("=".repeat(60));
    System.out.println("         CHATFLOW CLIENT - LOAD TEST");
    System.out.println("=".repeat(60));
    System.out.println("Server URL:      " + baseUrl);
    System.out.println("Total Messages:  " + TOTAL_MESSAGES);
    System.out.println("Warmup:          " + WARMUP_THREADS + " threads × " + WARMUP_MESSAGES_PER_THREAD + " messages");
    System.out.println("Main Phase:      " + MAIN_THREADS + " threads");
    System.out.println("=".repeat(60) + "\n");

    // Phase 1: Warmup
    System.out.println("Starting WARMUP phase...");
    runWarmupPhase(baseUrl);

    // Phase 2: Main load
    System.out.println("\nStarting MAIN phase...");
    runMainPhase(baseUrl);

    // Print results
    MetricsCollector.printSummary();

    // Perform detailed analysis
    System.out.println("\nPerforming detailed performance analysis...");
    PerformanceAnalyzer.Statistics stats = PerformanceAnalyzer.analyze(MetricsCollector.getMessageRecords());
    PerformanceAnalyzer.printStatistics(stats);

    // Export to CSV
    System.out.println("\nExporting metrics to CSV...");
    MetricsCollector.exportToCSV("message_metrics.csv");

    // Generate visualizations
    System.out.println("\nGenerating visualizations...");
    ThroughputVisualizer.createThroughputChart(stats.throughputOverTime, "throughput_chart.png");
    ThroughputVisualizer.createMessageTypeChart(stats.messageTypeDist, "message_type_chart.png");

    System.out.println("\n" + "=".repeat(60));
    System.out.println("         LOAD TEST COMPLETED SUCCESSFULLY");
    System.out.println("=".repeat(60));
    System.out.println("\nGenerated files:");
    System.out.println("  - message_metrics.csv (detailed per-message data)");
    System.out.println("  - throughput_chart.png (throughput over time)");
    System.out.println("  - message_type_chart.png (message type distribution)");
    System.out.println("=".repeat(60) + "\n");
  }

  private static void runWarmupPhase(String baseUrl) throws InterruptedException {
    MetricsCollector.startWarmup();

    int warmupTotal = WARMUP_THREADS * WARMUP_MESSAGES_PER_THREAD;
    BlockingQueue<Message> queue = new ArrayBlockingQueue<>(warmupTotal + 1000);

    // Start message generator for warmup
    Thread generator = new Thread(new HybridMessageGenerator(queue, warmupTotal));
    generator.start();

    // Start warmup workers (each sends exactly 1000 messages)
    Thread[] workers = new Thread[WARMUP_THREADS];
    for (int i = 0; i < WARMUP_THREADS; i++) {
      workers[i] = new Thread(new ChatWorker(queue, baseUrl, i + 1, WARMUP_MESSAGES_PER_THREAD));
      workers[i].start();
    }

    // Wait for all warmup threads to complete
    generator.join();
    for (Thread t : workers) t.join();

    MetricsCollector.endWarmup();
    System.out.println("Warmup phase completed.");
  }

  private static void runMainPhase(String baseUrl) throws InterruptedException {
    MetricsCollector.startMain();

    int remainingMessages = TOTAL_MESSAGES - (WARMUP_THREADS * WARMUP_MESSAGES_PER_THREAD);
    BlockingQueue<Message> queue = new ArrayBlockingQueue<>(50_000);

    // Start message generator for remaining messages
    Thread generator = new Thread(new HybridMessageGenerator(queue, remainingMessages));
    generator.start();

    // Start main phase workers (unlimited messages until queue is empty)
    Thread[] workers = new Thread[MAIN_THREADS];
    for (int i = 0; i < MAIN_THREADS; i++) {
      workers[i] = new Thread(new ChatWorker(queue, baseUrl, WARMUP_THREADS + i + 1));
      workers[i].start();
    }

    // Wait for completion
    generator.join();
    for (Thread t : workers) t.join();

    MetricsCollector.endMain();
    System.out.println("Main phase completed.");
  }

  private static String getBaseUrl(String[] args) {
    // Priority: 1. Command-line arg, 2. Environment variable, 3. Default localhost
    if (args.length > 0) {
      return args[0];
    }

    String envUrl = System.getenv("SERVER_URL");
    if (envUrl != null && !envUrl.isEmpty()) {
      return envUrl;
    }

    return "ws://localhost:8080";
  }
}