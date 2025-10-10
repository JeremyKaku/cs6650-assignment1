import java.util.*;
import java.util.concurrent.ConcurrentLinkedQueue;

public class PerformanceAnalyzer {

  public static class Statistics {
    public double mean;
    public double median;
    public double p95;
    public double p99;
    public double min;
    public double max;
    public int totalMessages;
    public Map<String, Integer> messageTypeDist;
    public Map<String, Double> throughputPerRoom;
    public Map<Long, Integer> throughputOverTime;
  }

  public static Statistics analyze(ConcurrentLinkedQueue<MessageRecord> records) {
    Statistics stats = new Statistics();

    if (records.isEmpty()) {
      return stats;
    }

    // Collect latencies
    List<Double> latencies = new ArrayList<>();
    Map<String, Integer> typeCount = new HashMap<>();
    Map<String, Long> roomFirstMsg = new HashMap<>();
    Map<String, Long> roomLastMsg = new HashMap<>();
    Map<String, Integer> roomMessageCount = new HashMap<>();
    Map<Long, Integer> timeBuckets = new TreeMap<>();

    for (MessageRecord record : records) {
      latencies.add(record.latencyMs);

      // Message type distribution
      typeCount.merge(record.messageType, 1, Integer::sum);

      // Per-room tracking
      roomMessageCount.merge(record.roomId, 1, Integer::sum);
      roomFirstMsg.putIfAbsent(record.roomId, record.sendTimestamp);
      roomLastMsg.put(record.roomId, record.ackTimestamp);

      // Throughput over time (10-second buckets)
      long bucket = (record.sendTimestamp / 10000) * 10000;
      timeBuckets.merge(bucket, 1, Integer::sum);
    }

    // Sort latencies for percentile calculations
    Collections.sort(latencies);
    stats.totalMessages = latencies.size();

    // Calculate statistics
    stats.min = latencies.get(0);
    stats.max = latencies.get(latencies.size() - 1);

    // Mean
    double sum = 0;
    for (double latency : latencies) {
      sum += latency;
    }
    stats.mean = sum / latencies.size();

    // Median
    stats.median = getPercentile(latencies, 50);

    // Percentiles
    stats.p95 = getPercentile(latencies, 95);
    stats.p99 = getPercentile(latencies, 99);

    // Message type distribution
    stats.messageTypeDist = typeCount;

    // Throughput per room (messages/second)
    stats.throughputPerRoom = new HashMap<>();
    for (String roomId : roomMessageCount.keySet()) {
      long duration = roomLastMsg.get(roomId) - roomFirstMsg.get(roomId);
      if (duration > 0) {
        double throughput = roomMessageCount.get(roomId) / (duration / 1000.0);
        stats.throughputPerRoom.put(roomId, throughput);
      }
    }

    // Throughput over time
    stats.throughputOverTime = new LinkedHashMap<>(timeBuckets);

    return stats;
  }

  private static double getPercentile(List<Double> sorted, int percentile) {
    int index = (int) Math.ceil(percentile / 100.0 * sorted.size()) - 1;
    index = Math.max(0, Math.min(index, sorted.size() - 1));
    return sorted.get(index);
  }

  public static void printStatistics(Statistics stats) {
    System.out.println("\n" + "=".repeat(60));
    System.out.println("              DETAILED PERFORMANCE ANALYSIS");
    System.out.println("=".repeat(60));

    // Response time statistics
    System.out.println("\n[RESPONSE TIME STATISTICS]");
    System.out.printf("  Total Messages:  %d\n", stats.totalMessages);
    System.out.printf("  Mean Latency:    %.3f ms\n", stats.mean);
    System.out.printf("  Median Latency:  %.3f ms\n", stats.median);
    System.out.printf("  95th Percentile: %.3f ms\n", stats.p95);
    System.out.printf("  99th Percentile: %.3f ms\n", stats.p99);
    System.out.printf("  Min Latency:     %.3f ms\n", stats.min);
    System.out.printf("  Max Latency:     %.3f ms\n", stats.max);

    // Message type distribution
    if (stats.messageTypeDist != null && !stats.messageTypeDist.isEmpty()) {
      System.out.println("\n[MESSAGE TYPE DISTRIBUTION]");
      for (Map.Entry<String, Integer> entry : stats.messageTypeDist.entrySet()) {
        double percentage = (entry.getValue() * 100.0) / stats.totalMessages;
        System.out.printf("  %-8s: %6d messages (%.1f%%)\n",
            entry.getKey(), entry.getValue(), percentage);
      }
    }

    // Throughput per room
    if (stats.throughputPerRoom != null && !stats.throughputPerRoom.isEmpty()) {
      System.out.println("\n[THROUGHPUT PER ROOM]");
      List<Map.Entry<String, Double>> sortedRooms = new ArrayList<>(stats.throughputPerRoom.entrySet());
      sortedRooms.sort((a, b) -> {
        // Sort by room ID numerically
        try {
          return Integer.compare(Integer.parseInt(a.getKey()), Integer.parseInt(b.getKey()));
        } catch (NumberFormatException e) {
          return a.getKey().compareTo(b.getKey());
        }
      });

      for (Map.Entry<String, Double> entry : sortedRooms) {
        System.out.printf("  Room %s: %.2f msg/sec\n", entry.getKey(), entry.getValue());
      }
    }

    System.out.println("\n" + "=".repeat(60));
  }
}
