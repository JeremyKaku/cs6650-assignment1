import org.jfree.chart.ChartFactory;
import org.jfree.chart.ChartUtils;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.plot.PlotOrientation;
import org.jfree.data.category.DefaultCategoryDataset;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Map;

public class ThroughputVisualizer {

  public static void createThroughputChart(Map<Long, Integer> throughputOverTime, String filename) {
    if (throughputOverTime == null || throughputOverTime.isEmpty()) {
      System.err.println("No throughput data available for visualization.");
      return;
    }

    // Create dataset
    DefaultCategoryDataset dataset = new DefaultCategoryDataset();
    SimpleDateFormat sdf = new SimpleDateFormat("HH:mm:ss");

    for (Map.Entry<Long, Integer> entry : throughputOverTime.entrySet()) {
      String timeLabel = sdf.format(new Date(entry.getKey()));
      // Convert to messages per second (10-second buckets)
      double messagesPerSecond = entry.getValue() / 10.0;
      dataset.addValue(messagesPerSecond, "Messages/sec", timeLabel);
    }

    // Create chart
    JFreeChart lineChart = ChartFactory.createLineChart(
        "Throughput Over Time",
        "Time (10-second buckets)",
        "Messages per Second",
        dataset,
        PlotOrientation.VERTICAL,
        true, true, false
    );

    // Save to file
    try {
      ChartUtils.saveChartAsPNG(new File(filename), lineChart, 1200, 600);
      System.out.println("Throughput chart saved to " + filename);
    } catch (IOException e) {
      System.err.println("Failed to save chart: " + e.getMessage());
    }
  }

  public static void createMessageTypeChart(Map<String, Integer> messageTypeDist, String filename) {
    if (messageTypeDist == null || messageTypeDist.isEmpty()) {
      System.err.println("No message type data available for visualization.");
      return;
    }

    // Create dataset
    DefaultCategoryDataset dataset = new DefaultCategoryDataset();

    for (Map.Entry<String, Integer> entry : messageTypeDist.entrySet()) {
      dataset.addValue(entry.getValue(), "Messages", entry.getKey());
    }

    // Create chart
    JFreeChart barChart = ChartFactory.createBarChart(
        "Message Type Distribution",
        "Message Type",
        "Count",
        dataset,
        PlotOrientation.VERTICAL,
        true, true, false
    );

    // Save to file
    try {
      ChartUtils.saveChartAsPNG(new File(filename), barChart, 800, 600);
      System.out.println("Message type distribution chart saved to " + filename);
    } catch (IOException e) {
      System.err.println("Failed to save chart: " + e.getMessage());
    }
  }
}
