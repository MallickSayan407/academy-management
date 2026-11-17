package com.subrata.studentmanagement.service;
import com.subrata.studentmanagement.repository.AcademicActivationLockRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
@Service
public class AcademicActivationLockService {
    private static final Byte LOCK_ID = (byte) 1;
    private final AcademicActivationLockRepository lockRepository;
    public AcademicActivationLockService(
            AcademicActivationLockRepository lockRepository
    ) {
        this.lockRepository = lockRepository;
    }
    @Transactional(propagation = Propagation.MANDATORY)
    public void acquireActivationLock() {
        lockRepository.findByIdForUpdate(LOCK_ID)
                .orElseThrow(() -> new IllegalStateException(
                        "Academic activation lock row is missing. "
                                + "Ensure migration V11 has been applied."
                ));
    }
}