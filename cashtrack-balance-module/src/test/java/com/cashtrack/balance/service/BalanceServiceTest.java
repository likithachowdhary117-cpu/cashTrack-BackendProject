package com.cashtrack.balance.service;

import com.cashtrack.api.*;
import com.cashtrack.balance.entity.TransactionRecord;
import com.cashtrack.balance.repository.TransactionHistoryRepository;
import io.grpc.stub.StreamObserver;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import com.cashtrack.account.entity.Account;
import com.cashtrack.account.repository.AccountRepository;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class BalanceServiceTest {

    @Mock
    private TransactionHistoryRepository historyRepository;

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private StreamObserver<BalanceResponse> balanceResponseObserver;

    @Mock
    private StreamObserver<StatementResponse> statementResponseObserver;

    @Mock
    private StreamObserver<HistoryResponse> historyResponseObserver;

    @InjectMocks
    private BalanceServiceGrpcImpl balanceService;

    private List<TransactionRecord> transactionRecords;
    private Account testAccount;

    @BeforeEach
    void setUp() {
        TransactionRecord record1 = new TransactionRecord();
        record1.setId("REC-001");
        record1.setAccountId("ACC-001");
        record1.setAmount(500.0);
        record1.setType("DEBIT");
        record1.setTimestamp(LocalDateTime.now().minusHours(1));

        TransactionRecord record2 = new TransactionRecord();
        record2.setId("REC-002");
        record2.setAccountId("ACC-001");
        record2.setAmount(1000.0);
        record2.setType("CREDIT");
        record2.setTimestamp(LocalDateTime.now().minusHours(2));

        TransactionRecord record3 = new TransactionRecord();
        record3.setId("REC-003");
        record3.setAccountId("ACC-001");
        record3.setAmount(200.0);
        record3.setType("DEBIT");
        record3.setTimestamp(LocalDateTime.now().minusHours(3));

        transactionRecords = Arrays.asList(record1, record2, record3);
        
        testAccount = new Account();
        testAccount.setAccountId("ACC-001");
        testAccount.setBalance(1500.50);
    }

    // ========== getBalance Tests ==========

    @Test
    void getBalance_Success() {
        BalanceRequest request = BalanceRequest.newBuilder()
                .setAccountId("ACC-001")
                .build();

        when(accountRepository.findById("ACC-001")).thenReturn(java.util.Optional.of(testAccount));

        balanceService.getBalance(request, balanceResponseObserver);

        verify(balanceResponseObserver).onNext(argThat(response ->
                response.getAccountId().equals("ACC-001") &&
                response.getBalance() == 1500.50
        ));
        verify(balanceResponseObserver).onCompleted();
        verifyNoInteractions(historyRepository);
    }

    @Test
    void getBalance_DifferentAccount() {
        BalanceRequest request = BalanceRequest.newBuilder()
                .setAccountId("ACC-999")
                .build();

        when(accountRepository.findById("ACC-999")).thenReturn(java.util.Optional.empty());

        balanceService.getBalance(request, balanceResponseObserver);

        verify(balanceResponseObserver).onNext(argThat(response ->
                response.getAccountId().equals("ACC-999") &&
                response.getBalance() == -1.0
        ));
        verify(balanceResponseObserver).onCompleted();
    }

    // ========== getMiniStatement Tests ==========

    @Test
    void getMiniStatement_Success() {
        StatementRequest request = StatementRequest.newBuilder()
                .setAccountId("ACC-001")
                .build();

        balanceService.getMiniStatement(request, statementResponseObserver);

        verify(statementResponseObserver).onNext(argThat(response ->
                response.getAccountId().equals("ACC-001") &&
                response.getStatementDetails().contains("Mini Statement")
        ));
        verify(statementResponseObserver).onCompleted();
    }



    @Test
    void getDetailedStatement_Success() {
        when(historyRepository.findByAccountIdOrderByTimestampDesc("ACC-001"))
                .thenReturn(transactionRecords);

        StatementRequest request = StatementRequest.newBuilder()
                .setAccountId("ACC-001")
                .build();

        balanceService.getDetailedStatement(request, statementResponseObserver);

        verify(historyRepository).findByAccountIdOrderByTimestampDesc("ACC-001");
        verify(statementResponseObserver).onNext(argThat(response ->
                response.getAccountId().equals("ACC-001") &&
                response.getStatementDetails().contains("Detailed Statement") &&
                response.getStatementDetails().contains("500.0") &&
                response.getStatementDetails().contains("1000.0")
        ));
        verify(statementResponseObserver).onCompleted();
    }

    @Test
    void getTransactionHistory_Success() {
        when(historyRepository.findByAccountIdOrderByTimestampDesc("ACC-001"))
                .thenReturn(transactionRecords);

        HistoryRequest request = HistoryRequest.newBuilder()
                .setAccountId("ACC-001")
                .build();

        balanceService.getTransactionHistory(request, historyResponseObserver);

        verify(historyRepository).findByAccountIdOrderByTimestampDesc("ACC-001");
        verify(historyResponseObserver).onNext(argThat(response ->
                response.getAccountId().equals("ACC-001") &&
                response.getHistoryDetails().contains("500.0") &&
                response.getHistoryDetails().contains("1000.0")
        ));
        verify(historyResponseObserver).onCompleted();
    }

    private TransactionRecord createRecord(String id, double amount, String type) {
        TransactionRecord record = new TransactionRecord();
        record.setId(id);
        record.setAccountId("ACC-001");
        record.setAmount(amount);
        record.setType(type);
        record.setTimestamp(LocalDateTime.now());
        return record;
    }
}
