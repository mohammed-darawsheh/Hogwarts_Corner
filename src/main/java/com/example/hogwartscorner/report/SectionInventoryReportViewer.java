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

public final class SectionInventoryReportViewer {

    private static final String REPORT_PATH =
            "/com/example/hogwartscorner/reports/SectionInventory.jrxml";

    private SectionInventoryReportViewer() {
    }

    public static void show(int managerId, LocalDate startDate, LocalDate endDate) {
        Task<JasperPrint> reportTask = new Task<>() {
            @Override
            protected JasperPrint call() throws Exception {
                try (InputStream reportStream =
                             SectionInventoryReportViewer.class.getResourceAsStream(REPORT_PATH);
                     Connection connection =
                             DBConnection.getInstance().getConnection()) {

                    if (reportStream == null) {
                        throw new IllegalStateException(
                                "Report file was not found: " + REPORT_PATH
                        );
                    }

                    Map<String, Object> parameters = new HashMap<>();
                    parameters.put("managerId", managerId);
                    parameters.put("startDate", Date.valueOf(startDate));
                    parameters.put("endDate", Date.valueOf(endDate));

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
                        "No managed section was found for this section manager."
                );
                return;
            }

            SwingUtilities.invokeLater(() -> {
                JasperViewer viewer = new JasperViewer(print, false);
                viewer.setTitle("Section Inventory Report");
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
                "section-inventory-report"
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
