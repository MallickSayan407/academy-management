package com.subrata.studentmanagement.service.face;
import com.subrata.studentmanagement.entity.StaffFaceProfile;
import com.subrata.studentmanagement.entity.UserAccount;
import com.subrata.studentmanagement.exception.AttendanceConflictException;
import com.subrata.studentmanagement.exception.UserAccountNotFoundException;
import com.subrata.studentmanagement.repository.StaffFaceProfileRepository;
import com.subrata.studentmanagement.repository.UserAccountRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
@Service
public class StaffFaceEnrollmentTransactionService {
    private final UserAccountRepository userAccountRepository;
    private final StaffFaceProfileRepository staffFaceProfileRepository;
    public StaffFaceEnrollmentTransactionService(
            UserAccountRepository userAccountRepository,
            StaffFaceProfileRepository staffFaceProfileRepository
    ) {
        this.userAccountRepository = userAccountRepository;
        this.staffFaceProfileRepository = staffFaceProfileRepository;
    }
    @Transactional
    public LocalDateTime saveEnrollment(
            Long userAccountId,
            byte[] encryptedEmbedding
    ) {
        if (userAccountId == null || userAccountId <= 0) {
            throw new IllegalArgumentException(
                    "A valid account is required."
            );
        }
        if (encryptedEmbedding == null || encryptedEmbedding.length == 0) {
            throw new IllegalArgumentException(
                    "Encrypted face embedding is required."
            );
        }
        UserAccount account = userAccountRepository
                .findByIdForUpdate(userAccountId)
                .orElseThrow(() ->
                        new UserAccountNotFoundException(
                                "Authenticated account was not found."
                        )
                );
        // Revalidate after acquiring the account lock.
        StaffFaceEnrollmentValidator.validateEligibleAccount(account);
        if (staffFaceProfileRepository.existsByUserAccount_Id(
                account.getId()
        )) {
            throw new AttendanceConflictException(
                    "A face profile already exists for this account. "
                            + "An authorized recovery process is required "
                            + "to replace it."
            );
        }
        LocalDateTime enrolledAt = LocalDateTime.now();
        StaffFaceProfile profile = new StaffFaceProfile();
        profile.setUserAccount(account);
        profile.setEncryptedEmbedding(encryptedEmbedding);
        profile.setActive(true);
        profile.setEnrolledAt(enrolledAt);
        staffFaceProfileRepository.saveAndFlush(profile);
        return enrolledAt;
    }
}