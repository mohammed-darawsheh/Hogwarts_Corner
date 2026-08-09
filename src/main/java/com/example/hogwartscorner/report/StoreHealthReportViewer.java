package com.example.hogwartscorner.report;

import com.example.hogwartscorner.DBConnection;
import javafx.concurrent.Task;
import javafx.scene.control.Alert;
import net.sf.jasperreports.engine.JasperCompileManager;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.JasperReport;
import net.sf.jasperreports.view.JasperViewer;

import javax.swing.SwingUtilities;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.Date;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

public final class StoreHealthReportViewer {

    private static final String REPORT_PATH =
            "/com/example/hogwartscorner/reports/StoreHealth.jrxml";

    private StoreHealthReportViewer() {
    }

    public static void show(LocalDate startDate, LocalDate endDate) {
        Task<JasperPrint> reportTask = new Task<>() {
            @Override
            protected JasperPrint call() throws Exception {

                try (InputStream reportStream =
                             StoreHealthReportViewer.class.getResourceAsStream(REPORT_PATH);
                     Connection connection =
                             DBConnection.getInstance().getConnection()) {

                    if (reportStream == null) {
                        throw new IllegalStateException(
                                "Report file was not found: " + REPORT_PATH
                        );
                    }

                    Map<String, Object> parameters = new HashMap<>();
                    parameters.put("startDate", startDate != null ? Date.valueOf(startDate) : null);
                    parameters.put("endDate", endDate != null ? Date.valueOf(endDate) : null);

                    JasperReport report =
                            JasperCompileManager.compileReport(reportStream);

                    return JasperFillManager.fillReport(
                            report,
                            parameters,
                            connection
                    );
                }
            }
        };

        reportTask.setOnSucceeded(event -> {
            JasperPrint print = reportTask.getValue();

            if (print == null || print.getPages().isEmpty()) {
                showError(
                        "Report unavailable",
                        "No report data found for the selected date range."
                );
                return;
            }

            SwingUtilities.invokeLater(() -> {
                JasperViewer viewer = new JasperViewer(print, false);
                viewer.setTitle("Store Health Report");
                viewer.setVisible(true);
            });
        });

        reportTask.setOnFailed(event -> {
            Throwable error = reportTask.getException();
            if (error != null) {
                error.printStackTrace();
            }

            showError(
                    "Could not open report",
                    error == null || error.getMessage() == null
                            ? "An unexpected error occurred while creating the report."
                            : error.getMessage()
            );
        });

        Thread reportThread = new Thread(
                reportTask,
                "store-health-report"
        );
        reportThread.setDaemon(true);
        reportThread.start();
    }

    private static void showError(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}