package com.cashtrack.reconciliation.service;

import com.cashtrack.api.*;
import com.cashtrack.reconciliation.entity.AtmJournal;
import com.cashtrack.reconciliation.repository.AtmJournalRepository;
import io.grpc.stub.StreamObserver;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class ReconciliationServiceTest {

    @Mock
    private AtmJournalRepository atmJournalRepository;

    @Mock
    private StreamObserver<ReconcileResponse> reconcileResponseObserver;

    @Mock
    private StreamObserver<MismatchResponse> mismatchResponseObserver;

    @Mock
    private StreamObserver<SettlementResponse> settlementResponseObserver;

    @InjectMocks
    private ReconciliationServiceGrpcImpl reconciliationService;

    @BeforeEach
    void setUp() {
    }

    @Test
    void reconcileTransactions_Success() {
        ReconcileRequest request = ReconcileRequest.newBuilder()
                .setDate("2026-05-07")
                .build();

        AtmJournal journal = new AtmJournal();
        when(atmJournalRepository.findByEventTimestampBetween(any(), any())).thenReturn(List.of(journal));

        reconciliationService.reconcileTransactions(request, reconcileResponseObserver);

        verify(reconcileResponseObserver).onNext(argThat(response ->
                response.getStatus().contains("BALANCED") || response.getStatus().contains("DISCREPANCY_FOUND")
        ));
        verify(reconcileResponseObserver).onCompleted();
    }

    @Test
    void detectMismatch_Success() {
        MismatchRequest request = MismatchRequest.newBuilder()
                .setDate("2026-05-07")
                .build();

        reconciliationService.detectMismatch(request, mismatchResponseObserver);

        verify(mismatchResponseObserver).onNext(argThat(response ->
                response.getStatus().equals("ANALYSIS_COMPLETE")
        ));
        verify(mismatchResponseObserver).onCompleted();
    }

    @Test
    void resolveMismatch_Success() {
        ResolveMismatchRequest request = ResolveMismatchRequest.newBuilder()
                .setMismatchId("MIS-001")
                .setResolution("Corrected")
                .build();

        reconciliationService.resolveMismatch(request, reconcileResponseObserver);

        verify(reconcileResponseObserver).onNext(argThat(response ->
                response.getStatus().contains("RESOLVED")
        ));
        verify(reconcileResponseObserver).onCompleted();
    }

    @Test
    void generateSettlementReport_Success() {
        SettlementRequest request = SettlementRequest.newBuilder()
                .setDate("2026-05-07")
                .build();

        AtmJournal journal = new AtmJournal();
        journal.setAmount(500.0);
        when(atmJournalRepository.findByEventTimestampBetween(any(), any())).thenReturn(List.of(journal));

        reconciliationService.generateSettlementReport(request, settlementResponseObserver);

        verify(settlementResponseObserver).onNext(argThat(response ->
                response.getReportDetails().contains("500.00")
        ));
        verify(settlementResponseObserver).onCompleted();
    }
}
