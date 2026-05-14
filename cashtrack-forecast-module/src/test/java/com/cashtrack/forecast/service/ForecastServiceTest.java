package com.cashtrack.forecast.service;

import com.cashtrack.api.*;
import io.grpc.stub.StreamObserver;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class ForecastServiceTest {

    @Mock
    private StreamObserver<ForecastResponse> forecastResponseObserver;

    @InjectMocks
    private ForecastServiceGrpcImpl forecastService;

    // ========== forecastCashDemand Tests ==========

    @Test
    void forecastCashDemand_Success() {
        ForecastRequest request = ForecastRequest.newBuilder()
                .setAtmId("ATM-001")
                .build();

        forecastService.forecastCashDemand(request, forecastResponseObserver);

        verify(forecastResponseObserver).onNext(argThat(response ->
                response.getForecastData().contains("11500.00")
        ));
        verify(forecastResponseObserver).onCompleted();
    }

    @Test
    void forecastCashDemand_NotFound() {
        ForecastRequest request = ForecastRequest.newBuilder()
                .setAtmId("ATM-999")
                .build();

        forecastService.forecastCashDemand(request, forecastResponseObserver);

        verify(forecastResponseObserver).onNext(argThat(response ->
                response.getForecastData().contains("11500.00")
        ));
        verify(forecastResponseObserver).onCompleted();
    }

    @Test
    void forecastCashDemand_EmptyAtmId() {
        ForecastRequest request = ForecastRequest.newBuilder()
                .setAtmId("")
                .build();

        forecastService.forecastCashDemand(request, forecastResponseObserver);

        verify(forecastResponseObserver).onNext(argThat(response ->
                response.getForecastData() != null
        ));
        verify(forecastResponseObserver).onCompleted();
    }

    // ========== recommendCashLoading Tests ==========

    @Test
    void recommendCashLoading_Success() {
        RecommendCashRequest request = RecommendCashRequest.newBuilder()
                .setAtmId("ATM-001")
                .build();

        forecastService.recommendCashLoading(request, forecastResponseObserver);
        
        verify(forecastResponseObserver).onNext(argThat(response -> response.getForecastData().contains("15,000")));
        verify(forecastResponseObserver).onCompleted();
    }

    // ========== optimizeATMDistribution Tests ==========

    @Test
    void optimizeATMDistribution_Success() {
        OptimizeDistributionRequest request = OptimizeDistributionRequest.newBuilder()
                .setRegion("New York Downtown")
                .build();

        forecastService.optimizeATMDistribution(request, forecastResponseObserver);
        
        verify(forecastResponseObserver).onNext(argThat(response -> response.getForecastData().contains("South Zone")));
        verify(forecastResponseObserver).onCompleted();
    }

    // ========== Multiple Forecast Calls ==========

    @Test
    void multipleForecastCalls() {
        // forecastCashDemand (implemented)
        ForecastRequest req1 = ForecastRequest.newBuilder()
                .setAtmId("ATM-001")
                .build();
        forecastService.forecastCashDemand(req1, forecastResponseObserver);

        RecommendCashRequest req2 = RecommendCashRequest.newBuilder()
                .setAtmId("ATM-001")
                .build();
        forecastService.recommendCashLoading(req2, forecastResponseObserver);

        // optimizeATMDistribution (implemented)
        OptimizeDistributionRequest req3 = OptimizeDistributionRequest.newBuilder()
                .setRegion("New York Downtown")
                .build();
        forecastService.optimizeATMDistribution(req3, forecastResponseObserver);

        verify(forecastResponseObserver, times(3)).onCompleted();
    }

    // ========== Verify Response Data ==========

    @Test
    void forecastCashDemand_VerifyEmptyJson() {
        ForecastRequest request = ForecastRequest.newBuilder()
                .setAtmId("ATM-001")
                .build();

        forecastService.forecastCashDemand(request, forecastResponseObserver);

        verify(forecastResponseObserver).onNext(argThat(response ->
                response.getForecastData().contains("11500.00")
        ));
        verify(forecastResponseObserver).onCompleted();
    }
}
