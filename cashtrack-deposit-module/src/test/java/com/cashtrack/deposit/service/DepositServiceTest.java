package com.cashtrack.deposit.service;

import com.cashtrack.api.*;
import com.cashtrack.deposit.entity.DepositTransaction;
import com.cashtrack.deposit.repository.DepositRepository;
import io.grpc.stub.StreamObserver;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.cashtrack.account.entity.Account;
import com.cashtrack.account.repository.AccountRepository;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class DepositServiceTest {

    @Mock
    private DepositRepository depositRepository;

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private StreamObserver<TransactionResponse> responseObserver;

    @InjectMocks
    private DepositServiceGrpcImpl depositService;

    private DepositTransaction activeTransaction;

    @BeforeEach
    void setUp() {
        activeTransaction = new DepositTransaction();
        activeTransaction.setTransactionId("TXN-D-001");
        activeTransaction.setAccountId("ACC-001");
        activeTransaction.setAtmId("ATM-001");
        activeTransaction.setAmount(1000.0);
        activeTransaction.setStatus("INITIATED");
    }

    // ========== initiateDeposit Tests ==========

    @Test
    void initiateDeposit_Success() {
        DepositRequest request = DepositRequest.newBuilder()
                .setAccountId("ACC-001")
                .setAtmId("ATM-001")
                .setAmount(1000.0)
                .build();

        when(depositRepository.save(any(DepositTransaction.class))).thenAnswer(invocation -> {
            DepositTransaction tx = invocation.getArgument(0);
            tx.setTransactionId("TXN-D-NEW");
            return tx;
        });
        
        Account acc = new Account();
        when(accountRepository.findById("ACC-001")).thenReturn(Optional.of(acc));

        depositService.initiateDeposit(request, responseObserver);

        ArgumentCaptor<DepositTransaction> txCaptor = ArgumentCaptor.forClass(DepositTransaction.class);
        verify(depositRepository).save(txCaptor.capture());
        DepositTransaction savedTx = txCaptor.getValue();

        assertEquals("ACC-001", savedTx.getAccountId());
        assertEquals("ATM-001", savedTx.getAtmId());
        assertEquals(1000.0, savedTx.getAmount());
        assertEquals("INITIATED", savedTx.getStatus());

        verify(responseObserver).onNext(argThat(response ->
                response.getTransactionId().equals("TXN-D-NEW") &&
                response.getStatus().equals("INITIATED") &&
                response.getMessage().contains("Deposit initiated")
        ));
        verify(responseObserver).onCompleted();
    }

    @Test
    void initiateDeposit_ZeroAmount() {
        DepositRequest request = DepositRequest.newBuilder()
                .setAccountId("ACC-001")
                .setAtmId("ATM-001")
                .setAmount(0.0)
                .build();

        when(depositRepository.save(any(DepositTransaction.class))).thenAnswer(invocation -> {
            DepositTransaction tx = invocation.getArgument(0);
            tx.setTransactionId("TXN-D-ZERO");
            return tx;
        });

        Account acc = new Account();
        when(accountRepository.findById("ACC-001")).thenReturn(Optional.of(acc));

        depositService.initiateDeposit(request, responseObserver);

        verify(depositRepository).save(argThat(tx -> tx != null && tx.getAmount() == 0.0));
        verify(responseObserver).onCompleted();
    }

    // ========== acceptCash Tests ==========

    @Test
    void acceptCash_Success() {
        activeTransaction.setStatus("INITIATED");
        when(depositRepository.findById("TXN-D-001")).thenReturn(Optional.of(activeTransaction));

        TransactionIdRequest request = TransactionIdRequest.newBuilder()
                .setTransactionId("TXN-D-001")
                .build();

        depositService.acceptCash(request, responseObserver);

        verify(depositRepository).save(argThat(tx -> tx.getStatus().equals("CASH_ACCEPTED")));
        verify(responseObserver).onNext(argThat(response ->
                response.getTransactionId().equals("TXN-D-001") &&
                response.getStatus().equals("CASH_ACCEPTED")
        ));
        verify(responseObserver).onCompleted();
    }

    @Test
    void acceptCash_NotFound() {
        when(depositRepository.findById("TXN-999")).thenReturn(Optional.empty());

        TransactionIdRequest request = TransactionIdRequest.newBuilder()
                .setTransactionId("TXN-999")
                .build();

        depositService.acceptCash(request, responseObserver);

        verify(depositRepository, never()).save(any());
        verify(responseObserver).onNext(argThat(response ->
                response.getStatus().equals("NOT_FOUND")
        ));
        verify(responseObserver).onCompleted();
    }

    // ========== validateDeposit Tests ==========

    @Test
    void validateDeposit_Success() {
        activeTransaction.setStatus("CASH_ACCEPTED");
        when(depositRepository.findById("TXN-D-001")).thenReturn(Optional.of(activeTransaction));

        TransactionIdRequest request = TransactionIdRequest.newBuilder()
                .setTransactionId("TXN-D-001")
                .build();

        depositService.validateDeposit(request, responseObserver);

        verify(depositRepository).save(argThat(tx -> tx.getStatus().equals("VALIDATED")));
        verify(responseObserver).onNext(argThat(response ->
                response.getStatus().equals("VALIDATED")
        ));
        verify(responseObserver).onCompleted();
    }

    @Test
    void validateDeposit_NotFound() {
        when(depositRepository.findById("TXN-999")).thenReturn(Optional.empty());

        TransactionIdRequest request = TransactionIdRequest.newBuilder()
                .setTransactionId("TXN-999")
                .build();

        depositService.validateDeposit(request, responseObserver);

        verify(depositRepository, never()).save(any());
        verify(responseObserver).onNext(argThat(response ->
                response.getStatus().equals("NOT_FOUND")
        ));
        verify(responseObserver).onCompleted();
    }

    // ========== confirmDeposit Tests ==========

    @Test
    void confirmDeposit_Success() {
        activeTransaction.setStatus("VALIDATED");
        when(depositRepository.findById("TXN-D-001")).thenReturn(Optional.of(activeTransaction));
        
        Account acc = new Account();
        acc.setBalance(5000.0);
        when(accountRepository.findById("ACC-001")).thenReturn(Optional.of(acc));

        TransactionIdRequest request = TransactionIdRequest.newBuilder()
                .setTransactionId("TXN-D-001")
                .build();

        depositService.confirmDeposit(request, responseObserver);

        verify(depositRepository).save(argThat(tx -> tx.getStatus().equals("COMPLETED")));
        verify(responseObserver).onNext(argThat(response ->
                response.getStatus().equals("SUCCESS")
        ));
        verify(responseObserver).onCompleted();
    }

    @Test
    void confirmDeposit_NotFound() {
        when(depositRepository.findById("TXN-999")).thenReturn(Optional.empty());

        TransactionIdRequest request = TransactionIdRequest.newBuilder()
                .setTransactionId("TXN-999")
                .build();

        depositService.confirmDeposit(request, responseObserver);

        verify(depositRepository, never()).save(any());
        verify(responseObserver).onNext(argThat(response ->
                response.getStatus().equals("NOT_FOUND")
        ));
        verify(responseObserver).onCompleted();
    }

    // ========== reconcileDeposit Tests ==========

    @Test
    void reconcileDeposit_Success() {
        activeTransaction.setStatus("SUCCESS");
        when(depositRepository.findById("TXN-D-001")).thenReturn(Optional.of(activeTransaction));

        TransactionIdRequest request = TransactionIdRequest.newBuilder()
                .setTransactionId("TXN-D-001")
                .build();

        depositService.reconcileDeposit(request, responseObserver);

        verify(depositRepository).save(argThat(tx -> tx.getStatus().equals("RECONCILED")));
        verify(responseObserver).onNext(argThat(response ->
                response.getStatus().equals("RECONCILED")
        ));
        verify(responseObserver).onCompleted();
    }

    @Test
    void reconcileDeposit_NotFound() {
        when(depositRepository.findById("TXN-999")).thenReturn(Optional.empty());

        TransactionIdRequest request = TransactionIdRequest.newBuilder()
                .setTransactionId("TXN-999")
                .build();

        depositService.reconcileDeposit(request, responseObserver);

        verify(depositRepository, never()).save(any());
        verify(responseObserver).onNext(argThat(response ->
                response.getStatus().equals("NOT_FOUND")
        ));
        verify(responseObserver).onCompleted();
    }

    // ========== State Transition Tests ==========

    @Test
    void depositFullLifecycle() {
        // Initiate
        DepositRequest initiateReq = DepositRequest.newBuilder()
                .setAccountId("ACC-001")
                .setAtmId("ATM-001")
                .setAmount(1000.0)
                .build();

        Account acc = new Account();
        acc.setBalance(5000.0);
        when(accountRepository.findById("ACC-001")).thenReturn(Optional.of(acc));

        when(depositRepository.save(any(DepositTransaction.class))).thenAnswer(invocation -> {
            DepositTransaction tx = invocation.getArgument(0);
            tx.setTransactionId("TXN-D-LIFECYCLE");
            return tx;
        });

        depositService.initiateDeposit(initiateReq, responseObserver);
        verify(responseObserver).onNext(argThat(r -> r.getStatus().equals("INITIATED")));

        // Accept Cash
        activeTransaction.setTransactionId("TXN-D-LIFECYCLE");
        activeTransaction.setStatus("INITIATED");
        when(depositRepository.findById("TXN-D-LIFECYCLE")).thenReturn(Optional.of(activeTransaction));

        TransactionIdRequest txIdReq = TransactionIdRequest.newBuilder()
                .setTransactionId("TXN-D-LIFECYCLE")
                .build();

        depositService.acceptCash(txIdReq, responseObserver);
        verify(responseObserver).onNext(argThat(r -> r.getStatus().equals("CASH_ACCEPTED")));

        // Validate
        activeTransaction.setStatus("CASH_ACCEPTED");
        depositService.validateDeposit(txIdReq, responseObserver);
        verify(responseObserver).onNext(argThat(r -> r.getStatus().equals("VALIDATED")));

        // Confirm
        activeTransaction.setStatus("VALIDATED");
        depositService.confirmDeposit(txIdReq, responseObserver);
        verify(responseObserver).onNext(argThat(r -> r.getStatus().equals("SUCCESS")));

        verify(responseObserver, times(4)).onCompleted();
    }

}
