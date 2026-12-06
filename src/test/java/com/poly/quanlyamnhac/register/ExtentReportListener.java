package com.poly.quanlyamnhac.register;

import com.aventstack.extentreports.ExtentReports;
import com.aventstack.extentreports.ExtentTest;
import com.aventstack.extentreports.reporter.ExtentSparkReporter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.junit.platform.engine.TestExecutionResult;
import org.junit.platform.launcher.TestExecutionListener;
import org.junit.platform.launcher.TestIdentifier;
import org.junit.platform.launcher.TestPlan;

/** Produces an Extent HTML report for JUnit 5 runs. */
public final class ExtentReportListener implements TestExecutionListener {
    private ExtentReports extent;
    private final Map<String, ExtentTest> tests = new ConcurrentHashMap<>();

    @Override
    public void testPlanExecutionStarted(TestPlan testPlan) {
        try {
            Files.createDirectories(Path.of("target", "extent-reports"));
        } catch (IOException e) {
            throw new IllegalStateException("Cannot create Extent report directory", e);
        }
        extent = new ExtentReports();
        extent.attachReporter(new ExtentSparkReporter("target/extent-reports/extent-report.html"));
        extent.setSystemInfo("Framework", "JUnit 5");
        extent.setSystemInfo("Project", "QuanLyAmNhac");
    }

    @Override
    public void executionStarted(TestIdentifier testIdentifier) {
        if (testIdentifier.isTest()) {
            tests.computeIfAbsent(testIdentifier.getUniqueId(),
                    id -> extent.createTest(testIdentifier.getDisplayName()));
        }
    }

    @Override
    public void executionSkipped(TestIdentifier testIdentifier, String reason) {
        if (testIdentifier.isTest()) {
            tests.computeIfAbsent(testIdentifier.getUniqueId(),
                    id -> extent.createTest(testIdentifier.getDisplayName())).skip(reason);
        }
    }

    @Override
    public void executionFinished(TestIdentifier testIdentifier, TestExecutionResult result) {
        if (!testIdentifier.isTest()) {
            return;
        }
        ExtentTest test = tests.computeIfAbsent(testIdentifier.getUniqueId(),
                id -> extent.createTest(testIdentifier.getDisplayName()));
        switch (result.getStatus()) {
            case SUCCESSFUL -> test.pass("Passed");
            case ABORTED -> test.skip(result.getThrowable().map(Throwable::getMessage).orElse("Aborted"));
            case FAILED -> test.fail(result.getThrowable().orElseGet(
                    () -> new AssertionError("Test failed without an exception")));
        }
    }

    @Override
    public void testPlanExecutionFinished(TestPlan testPlan) {
        if (extent != null) {
            extent.flush();
        }
    }
}
