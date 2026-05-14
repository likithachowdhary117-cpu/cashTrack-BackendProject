package com.cashtrack.machine.service;

import com.cashtrack.api.*;
import com.cashtrack.machine.entity.ATMMachine;
import com.cashtrack.machine.repository.ATMRepository;
import io.grpc.stub.StreamObserver;
import net.devh.boot.grpc.server.service.GrpcService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import java.util.Optional;

@GrpcService
@PreAuthorize("hasAnyRole('BANK_ADMIN', 'ATM_MACHINE')")
public class MachineServiceGrpcImpl extends MachineServiceGrpc.MachineServiceImplBase {

    @Autowired
    private ATMRepository atmRepository;

    @Override
    public void registerATM(RegisterATMRequest request, StreamObserver<ATMResponse> responseObserver) {
        ATMMachine atm = new ATMMachine();
        atm.setLocation(request.getLocation());
        atm.setCashBalance(0.0);
        atm.setStatus("ACTIVE");
        atmRepository.save(atm);

        responseObserver.onNext(ATMResponse.newBuilder()
                .setAtmId(atm.getId())
                .setStatus(atm.getStatus())
                .build());
        responseObserver.onCompleted();
    }

    @Override
    public void getATMCashStatus(ATMIdRequest request, StreamObserver<ATMCashResponse> responseObserver) {
        Optional<ATMMachine> atmOpt = atmRepository.findById(request.getAtmId());
        if (atmOpt.isPresent()) {
            responseObserver.onNext(ATMCashResponse.newBuilder()
                    .setAtmId(atmOpt.get().getId())
                    .setCashAvailable(atmOpt.get().getCashBalance())
                    .build());
        } else {
            responseObserver.onNext(ATMCashResponse.newBuilder()
                    .setAtmId(request.getAtmId())
                    .setCashAvailable(-1)
                    .build());
        }
        responseObserver.onCompleted();
    }

    @Override
    public void updateATMStatus(ATMStatusRequest request, StreamObserver<ATMResponse> responseObserver) {
        Optional<ATMMachine> atmOpt = atmRepository.findById(request.getAtmId());
        if (atmOpt.isPresent()) {
            ATMMachine atm = atmOpt.get();
            atm.setStatus(request.getStatus());
            atmRepository.save(atm);
            responseObserver.onNext(ATMResponse.newBuilder()
                    .setAtmId(atm.getId())
                    .setStatus(atm.getStatus())
                    .build());
        } else {
            responseObserver.onNext(ATMResponse.newBuilder()
                    .setAtmId(request.getAtmId())
                    .setStatus("NOT_FOUND")
                    .build());
        }
        responseObserver.onCompleted();
    }

    @Override
    public void loadCash(LoadCashRequest request, StreamObserver<ATMResponse> responseObserver) {
        Optional<ATMMachine> atmOpt = atmRepository.findById(request.getAtmId());
        if (atmOpt.isPresent()) {
            ATMMachine atm = atmOpt.get();
            atm.setCashBalance(atm.getCashBalance() + request.getAmount());
            if (atm.getCashBalance() > 0 && "OUT_OF_CASH".equals(atm.getStatus())) {
                atm.setStatus("ACTIVE");
            }
            atmRepository.save(atm);
            responseObserver.onNext(ATMResponse.newBuilder()
                    .setAtmId(atm.getId())
                    .setStatus(atm.getStatus())
                    .build());
        } else {
            responseObserver.onNext(ATMResponse.newBuilder()
                    .setAtmId(request.getAtmId())
                    .setStatus("NOT_FOUND")
                    .build());
        }
        responseObserver.onCompleted();
    }

    @Override
    public void reportATMFailure(ATMFailureRequest request, StreamObserver<ATMResponse> responseObserver) {
        Optional<ATMMachine> atmOpt = atmRepository.findById(request.getAtmId());
        if (atmOpt.isPresent()) {
            ATMMachine atm = atmOpt.get();
            atm.setStatus("OUT_OF_SERVICE");
            atmRepository.save(atm);
            responseObserver.onNext(ATMResponse.newBuilder()
                    .setAtmId(atm.getId())
                    .setStatus("OUT_OF_SERVICE")
                    .build());
        } else {
            responseObserver.onNext(ATMResponse.newBuilder()
                    .setAtmId(request.getAtmId())
                    .setStatus("NOT_FOUND")
                    .build());
        }
        responseObserver.onCompleted();
    }
}