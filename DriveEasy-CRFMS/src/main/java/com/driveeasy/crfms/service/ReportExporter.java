package com.driveeasy.crfms.service;

import java.util.Map;

/**
 * ISP / DIP interface for analytics & CSV export.
 */
public interface ReportExporter {
    Map<String, Object> buildExecutiveDashboard();
    String exportRevenueCsv();
    String exportFleetUsageCsv();
}
