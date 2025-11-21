import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.URI;
import java.io.PrintWriter;
import com.fasterxml.jackson.databind.ObjectMapper;

public class ChatClient {
  private static final int WARMUP_THREADS = 32;
  private static final int WARMUP_MESSAGES_PER_THREAD = 1000;
  private static final int TOTAL_MESSAGES = 150000;
  private static final int MAIN_THREADS = 32;

  public static void main(String[] args) throws Exception {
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

    // NEW: Query Metrics API (Assignment 3 requirement)
    System.out.println("\n" + "=".repeat(60));
    System.out.println("[QUERYING METRICS API - Assignment 3 Requirement]");
    System.out.println("=".repeat(60));
    queryMetricsAPI(baseUrl);

    System.out.println("\n" + "=".repeat(60));
    System.out.println("         LOAD TEST COMPLETED SUCCESSFULLY");
    System.out.println("=".repeat(60));
    System.out.println("\nGenerated files:");
    System.out.println("  - message_metrics.csv (detailed per-message data)");
    System.out.println("  - throughput_chart.png (throughput over time)");
    System.out.println("  - message_type_chart.png (message type distribution)");
    System.out.println("  - metrics_api_response.json (Assignment 3 requirement - SCREENSHOT THIS!)");
    System.out.println("=".repeat(60) + "\n");
  }

  private static void runWarmupPhase(String baseUrl) throws InterruptedException {
    MetricsCollector.startWarmup();

    int warmupTotal = WARMUP_THREADS * WARMUP_MESSAGES_PER_THREAD;
    BlockingQueue<Message> queue = new ArrayBlockingQueue<>(warmupTotal + 1000);

    Thread generator = new Thread(new HybridMessageGenerator(queue, warmupTotal));
    generator.start();

    Thread[] workers = new Thread[WARMUP_THREADS];
    for (int i = 0; i < WARMUP_THREADS; i++) {
      workers[i] = new Thread(new ChatWorker(queue, baseUrl, i + 1, WARMUP_MESSAGES_PER_THREAD));
      workers[i].start();
    }

    generator.join();
    for (Thread t : workers) t.join();

    MetricsCollector.endWarmup();
    System.out.println("Warmup phase completed.");
  }

  private static void runMainPhase(String baseUrl) throws InterruptedException {
    MetricsCollector.startMain();

    int remainingMessages = TOTAL_MESSAGES - (WARMUP_THREADS * WARMUP_MESSAGES_PER_THREAD);
    BlockingQueue<Message> queue = new ArrayBlockingQueue<>(50_000);

    Thread generator = new Thread(new HybridMessageGenerator(queue, remainingMessages));
    generator.start();

    Thread[] workers = new Thread[MAIN_THREADS];
    for (int i = 0; i < MAIN_THREADS; i++) {
      workers[i] = new Thread(new ChatWorker(queue, baseUrl, WARMUP_THREADS + i + 1));
      workers[i].start();
    }

    generator.join();
    for (Thread t : workers) t.join();

    MetricsCollector.endMain();
    System.out.println("Main phase completed.");
  }

  /**
   * NEW METHOD: Query the Metrics API (Assignment 3 requirement)
   * This must be called after test completion and logged for the report
   */
  private static void queryMetricsAPI(String baseUrl) {
    try {
      // TEMPORARY: Just use the ALB URL directly
      String metricsUrl = "http://chatflow-alb-1154142688.us-west-2.elb.amazonaws.com/api/metrics/all";

      System.out.println("\nQuerying: " + metricsUrl);
      System.out.println("Please wait, this may take 30-60 seconds...\n");

      HttpClient client = HttpClient.newHttpClient();

      HttpRequest request = HttpRequest.newBuilder()
          .uri(URI.create(metricsUrl))
          .GET()
          .timeout(java.time.Duration.ofSeconds(90))
          .build();

      HttpResponse<String> response = client.send(request,
          HttpResponse.BodyHandlers.ofString());

      if (response.statusCode() == 200) {
        ObjectMapper mapper = new ObjectMapper();
        Object json = mapper.readValue(response.body(), Object.class);
        String prettyJson = mapper.writerWithDefaultPrettyPrinter()
            .writeValueAsString(json);

        System.out.println("=".repeat(60));
        System.out.println("METRICS API RESPONSE");
        System.out.println("*** TAKE A SCREENSHOT OF THIS FOR YOUR REPORT! ***");
        System.out.println("=".repeat(60));
        System.out.println(prettyJson);
        System.out.println("=".repeat(60));

        try (PrintWriter writer = new PrintWriter("metrics_api_response.json")) {
          writer.println(prettyJson);
        }

        System.out.println("\n✓ SUCCESS: Metrics saved to metrics_api_response.json");

      } else {
        System.err.println("✗ ERROR: Status code: " + response.statusCode());
        System.err.println("Response: " + response.body());
      }

    } catch (Exception e) {
      System.err.println("✗ ERROR: " + e.getMessage());
      e.printStackTrace();
    }
  }

  private static String getBaseUrl(String[] args) {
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