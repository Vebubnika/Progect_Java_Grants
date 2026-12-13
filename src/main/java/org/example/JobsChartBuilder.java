package org.example;

import org.example.GrantAnalyticsRepository.YearAverageJobs;
import org.jfree.chart.ChartFactory;
import org.jfree.chart.ChartPanel;
import org.jfree.chart.ChartUtils;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.plot.PlotOrientation;
import org.jfree.data.category.DefaultCategoryDataset;
import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import java.io.File;
import java.io.IOException;
import java.util.List;

public class JobsChartBuilder {

    public JFreeChart createAverageJobsByYearChart(List<YearAverageJobs> data) {
        DefaultCategoryDataset dataset = new DefaultCategoryDataset();

        for (YearAverageJobs item : data) {
            dataset.addValue(
                    item.averageJobs(),
                    "Среднее число рабочих мест",
                    String.valueOf(item.fiscalYear())
            );
        }

        return ChartFactory.createBarChart(
                "Среднее количество рабочих мест по фискальным годам",
                "Фискальный год",
                "Среднее количество рабочих мест",
                dataset,
                PlotOrientation.VERTICAL,
                true,
                true,
                false
        );
    }

    public void showChartInWindow(JFreeChart chart) {
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("Статистика по рабочим местам");
            frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
            frame.add(new ChartPanel(chart));
            frame.pack();
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        });
    }

    public void saveChartAsPng(JFreeChart chart, String filePath, int width, int height)
            throws IOException {
                ChartUtils.saveChartAsPNG(new File(filePath), chart, width, height);
    }
}