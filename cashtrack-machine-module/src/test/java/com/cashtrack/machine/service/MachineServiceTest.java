package com.cashtrack.machine.service;

import com.cashtrack.api.*;
import com.cashtrack.machine.entity.ATMMachine;
import com.cashtrack.machine.repository.ATMRepository;
import io.grpc.stub.StreamObserver;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class MachineServiceTest {

    @Mock
    private ATMRepository atmRepository;

    @Mock
    private StreamObserver<ATMResponse> atmResponseObserver;

    @Mock
    private StreamObserver<ATMCashResponse> cashResponseObserver;

    @InjectMocks
    private MachineServiceGrpcImpl machineService;

    private ATMMachine activeATM;
    private ATMMachine outOfCashATM;

    @BeforeEach
    void setUp() {
        activeATM = new ATMMachine();
        activeATM.setId("ATM-001");
        activeATM.setLocation("123 Main St, New York, NY");
        activeATM.setCashBalance(50000.0);
        activeATM.setStatus("ACTIVE");

        outOfCashATM = new ATMMachine();
        outOfCashATM.setId("ATM-002");
        outOfCashATM.setLocation("456 Broadway, New York, NY");
        outOfCashATM.setCashBalance(0.0);
        outOfCashATM.setStatus("OUT_OF_CASH");
    }

    // ========== registerATM Tests ==========

    @Test
    void registerATM_Success() {
        RegisterATMRequest request = RegisterATMRequest.newBuilder()
                .setLocation("123 Main St, New York, NY")
                .build();

        when(atmRepository.save(any(ATMMachine.class))).thenAnswer(invocation -> {
            ATMMachine atm = invocation.getArgument(0);
            atm.setId("ATM-NEW");
            return atm;
        });

        machineService.registerATM(request, atmResponseObserver);

        ArgumentCaptor<ATMMachine> atmCaptor = ArgumentCaptor.forClass(ATMMachine.class);
        verify(atmRepository).save(atmCaptor.capture());
        ATMMachine savedATM = atmCaptor.getValue();

        assertEquals("123 Main St, New York, NY", savedATM.getLocation());
        assertEquals(0.0, savedATM.getCashBalance());
        assertEquals("ACTIVE", savedATM.getStatus());

        verify(atmResponseObserver).onNext(argThat(response ->
                response.getAtmId().equals("ATM-NEW") &&
                response.getStatus().equals("ACTIVE")
        ));
        verify(atmResponseObserver).onCompleted();
    }

    @Test
    void registerATM_VerifyInitialState() {
        RegisterATMRequest request = RegisterATMRequest.newBuilder()
                .setLocation("456 Broadway, New York, NY")
                .build();

        when(atmRepository.save(any(ATMMachine.class))).thenAnswer(invocation -> {
            ATMMachine atm = invocation.getArgument(0);
            // Simulate @GeneratedValue behavior
            if (atm.getId() == null) {
                atm.setId(java.util.UUID.randomUUID().toString());
            }
            return atm;
        });

        machineService.registerATM(request, atmResponseObserver);

        verify(atmRepository).save(argThat(atm ->
                atm.getCashBalance() == 0.0 &&
                atm.getStatus().equals("ACTIVE") &&
                atm.getLocation().equals("456 Broadway, New York, NY")
        ));
        verify(atmResponseObserver).onNext(argThat(response ->
                response.getAtmId() != null &&
                response.getStatus().equals("ACTIVE")
        ));
        verify(atmResponseObserver).onCompleted();
    }

    @Test
    void registerATM_EmptyLocation() {
        RegisterATMRequest request = RegisterATMRequest.newBuilder()
                .setLocation("")
                .build();

        when(atmRepository.save(any(ATMMachine.class))).thenAnswer(invocation -> {
            ATMMachine atm = invocation.getArgument(0);
            atm.setId("ATM-EMPTY");
            return atm;
        });

        machineService.registerATM(request, atmResponseObserver);

        verify(atmRepository).save(argThat(atm -> atm.getLocation().equals("")));
        verify(atmResponseObserver).onCompleted();
    }

    // ========== getATMCashStatus Tests ==========

    @Test
    void getATMCashStatus_Success() {
        when(atmRepository.findById("ATM-001")).thenReturn(Optional.of(activeATM));

        ATMIdRequest request = ATMIdRequest.newBuilder()
                .setAtmId("ATM-001")
                .build();

        machineService.getATMCashStatus(request, cashResponseObserver);

        verify(cashResponseObserver).onNext(argThat(response ->
                response.getAtmId().equals("ATM-001") &&
                response.getCashAvailable() == 50000.0
        ));
        verify(cashResponseObserver).onCompleted();
    }

    @Test
    void getATMCashStatus_OutOfCash() {
        when(atmRepository.findById("ATM-002")).thenReturn(Optional.of(outOfCashATM));

        ATMIdRequest request = ATMIdRequest.newBuilder()
                .setAtmId("ATM-002")
                .build();

        machineService.getATMCashStatus(request, cashResponseObserver);

        verify(cashResponseObserver).onNext(argThat(response ->
                response.getAtmId().equals("ATM-002") &&
                response.getCashAvailable() == 0.0
        ));
        verify(cashResponseObserver).onCompleted();
    }

    @Test
    void getATMCashStatus_NotFound() {
        when(atmRepository.findById("ATM-999")).thenReturn(Optional.empty());

        ATMIdRequest request = ATMIdRequest.newBuilder()
                .setAtmId("ATM-999")
                .build();

        machineService.getATMCashStatus(request, cashResponseObserver);

        verify(cashResponseObserver).onNext(argThat(response ->
                response.getAtmId().equals("ATM-999") &&
                response.getCashAvailable() == -1
        ));
        verify(cashResponseObserver).onCompleted();
    }

    @Test
    void getATMCashStatus_VerifyBalanceAccuracy() {
        activeATM.setCashBalance(123456.78);
        when(atmRepository.findById("ATM-001")).thenReturn(Optional.of(activeATM));

        ATMIdRequest request = ATMIdRequest.newBuilder()
                .setAtmId("ATM-001")
                .build();

        machineService.getATMCashStatus(request, cashResponseObserver);

        verify(cashResponseObserver).onNext(argThat(response ->
                response.getCashAvailable() == 123456.78
        ));
        verify(cashResponseObserver).onCompleted();
    }

    // ========== Integration Tests ==========

    @Test
    void updateATMStatus_Success() {
        when(atmRepository.findById("ATM-001")).thenReturn(Optional.of(activeATM));

        ATMStatusRequest request = ATMStatusRequest.newBuilder()
                .setAtmId("ATM-001")
                .setStatus("MAINTENANCE")
                .build();

        machineService.updateATMStatus(request, atmResponseObserver);

        verify(atmRepository).save(argThat(atm -> atm.getStatus().equals("MAINTENANCE")));
        verify(atmResponseObserver).onNext(argThat(r -> r.getStatus().equals("MAINTENANCE")));
        verify(atmResponseObserver).onCompleted();
    }

    @Test
    void loadCash_Success() {
        when(atmRepository.findById("ATM-002")).thenReturn(Optional.of(outOfCashATM));

        LoadCashRequest request = LoadCashRequest.newBuilder()
                .setAtmId("ATM-002")
                .setAmount(15000.0)
                .build();

        machineService.loadCash(request, atmResponseObserver);

        verify(atmRepository).save(argThat(atm -> atm.getCashBalance() == 15000.0 && atm.getStatus().equals("ACTIVE")));
        verify(atmResponseObserver).onNext(argThat(r -> r.getStatus().equals("ACTIVE")));
        verify(atmResponseObserver).onCompleted();
    }

    @Test
    void reportATMFailure_Success() {
        when(atmRepository.findById("ATM-001")).thenReturn(Optional.of(activeATM));

        ATMFailureRequest request = ATMFailureRequest.newBuilder()
                .setAtmId("ATM-001")
                .build();

        machineService.reportATMFailure(request, atmResponseObserver);

        verify(atmRepository).save(argThat(atm -> atm.getStatus().equals("OUT_OF_SERVICE")));
        verify(atmResponseObserver).onNext(argThat(r -> r.getStatus().equals("OUT_OF_SERVICE")));
        verify(atmResponseObserver).onCompleted();
    }
}
