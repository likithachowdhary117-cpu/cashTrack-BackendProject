package com.cashtrack.analytics.service;

import com.cashtrack.api.*;
import io.grpc.stub.StreamObserver;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import com.cashtrack.analytics.repository.AnalyticsSnapshotRepository;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class AnalyticsServiceTest {

    @Mock
    private AnalyticsSnapshotRepository analyticsSnapshotRepository;

    @Mock
    private StreamObserver<AnalyticsResponse> analyticsResponseObserver;

    @InjectMocks
    private AnalyticsServiceGrpcImpl analyticsService;

    // ========== getTransactionAnalytics Tests ==========

    @Test
    void getTransactionAnalytics_Success() {
        AnalyticsRequest request = AnalyticsRequest.newBuilder()
                .setDateRange("2026-05-01 to 2026-05-07")
                .build();

        when(analyticsSnapshotRepository.findAll()).thenReturn(Collections.emptyList());

        analyticsService.getTransactionAnalytics(request, analyticsResponseObserver);

        verify(analyticsResponseObserver).onNext(argThat(response ->
                response.getData().contains("No data available")
        ));
        verify(analyticsResponseObserver).onCompleted();
    }

    @Test
    void getTransactionAnalytics_EmptyDateRange() {
        AnalyticsRequest request = AnalyticsRequest.newBuilder()
                .setDateRange("")
                .build();

        when(analyticsSnapshotRepository.findAll()).thenReturn(Collections.emptyList());

        analyticsService.getTransactionAnalytics(request, analyticsResponseObserver);

        verify(analyticsResponseObserver).onNext(argThat(response ->
                response.getData() != null
        ));
        verify(analyticsResponseObserver).onCompleted();
    }

    @Test
    void getTransactionAnalytics_VerifyEmptyJson() {
        AnalyticsRequest request = AnalyticsRequest.newBuilder()
                .setDateRange("2026-05-01 to 2026-05-31")
                .build();

        when(analyticsSnapshotRepository.findAll()).thenReturn(Collections.emptyList());

        analyticsService.getTransactionAnalytics(request, analyticsResponseObserver);

        verify(analyticsResponseObserver).onNext(argThat(response ->
                response.getData().contains("No data available")
        ));
        verify(analyticsResponseObserver).onCompleted();
    }

    // ========== getATMUsageStats Tests ==========

    @Test
    void getATMUsageStats_Success() {
        AnalyticsATMIdRequest request = AnalyticsATMIdRequest.newBuilder()
                .setAtmId("ATM-001")
                .build();

        analyticsService.getATMUsageStats(request, analyticsResponseObserver);
        
        verify(analyticsResponseObserver).onNext(argThat(response -> response.getData().contains("85%")));
        verify(analyticsResponseObserver).onCompleted();
    }

    // ========== getRevenueReport Tests ==========

    @Test
    void getRevenueReport_Success() {
        RevenueRequest request = RevenueRequest.newBuilder()
                .setDateRange("2026-05-01 to 2026-05-07")
                .build();

        analyticsService.getRevenueReport(request, analyticsResponseObserver);
        
        verify(analyticsResponseObserver).onNext(argThat(response -> response.getData().contains("5000")));
        verify(analyticsResponseObserver).onCompleted();
    }

    // ========== getCustomerInsights Tests ==========

    @Test
    void getCustomerInsights_Success() {
        AnalyticsAccountIdRequest request = AnalyticsAccountIdRequest.newBuilder()
                .setAccountId("ACC-001")
                .build();

        analyticsService.getCustomerInsights(request, analyticsResponseObserver);
        
        verify(analyticsResponseObserver).onNext(argThat(response -> response.getData().contains("High ATM usage")));
        verify(analyticsResponseObserver).onCompleted();
    }

    // ========== Multiple Analytics Calls ==========

    @Test
    void multipleAnalyticsCalls() {
        when(analyticsSnapshotRepository.findAll()).thenReturn(Collections.emptyList());

        // Call getTransactionAnalytics
        AnalyticsRequest req1 = AnalyticsRequest.newBuilder()
                .setDateRange("2026-05-01 to 2026-05-07")
                .build();
        analyticsService.getTransactionAnalytics(req1, analyticsResponseObserver);

        AnalyticsATMIdRequest req2 = AnalyticsATMIdRequest.newBuilder()
                .setAtmId("ATM-001")
                .build();
        analyticsService.getATMUsageStats(req2, analyticsResponseObserver);

        // Call getRevenueReport
        RevenueRequest req3 = RevenueRequest.newBuilder()
                .setDateRange("2026-05-01 to 2026-05-07")
                .build();
        analyticsService.getRevenueReport(req3, analyticsResponseObserver);

        // Call getCustomerInsights
        AnalyticsAccountIdRequest req4 = AnalyticsAccountIdRequest.newBuilder()
                .setAccountId("ACC-001")
                .build();
        analyticsService.getCustomerInsights(req4, analyticsResponseObserver);

        verify(analyticsResponseObserver, times(4)).onCompleted();
    }
}
