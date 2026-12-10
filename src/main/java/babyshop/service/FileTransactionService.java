package babyshop.service;

import org.springframework.stereotype.Service;

import org.springframework.transaction.support
    .TransactionSynchronization;

import org.springframework.transaction.support
    .TransactionSynchronizationManager;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class FileTransactionService {

    private final FileStorageService fileStorageService;

    // ==========================================
    // DELETE FILE IF TRANSACTION ROLLS BACK
    // ==========================================

    public void deleteReviewImageOnRollback(
        String fileName
    ) {

        requireActiveTransaction();

        TransactionSynchronizationManager
            .registerSynchronization(

                new TransactionSynchronization() {

                    @Override
                    public void afterCompletion(
                        int status
                    ) {

                        if (status == STATUS_ROLLED_BACK) {

                            fileStorageService
                                .deleteReviewImageQuietly(
                                    fileName
                                );
                        }
                    }
                }
            );
    }

    // ==========================================
    // DELETE FILE AFTER SUCCESSFUL COMMIT
    // ==========================================

    public void deleteReviewImageAfterCommit(
        String fileName
    ) {

        requireActiveTransaction();

        TransactionSynchronizationManager
            .registerSynchronization(

                new TransactionSynchronization() {

                    @Override
                    public void afterCommit() {

                        fileStorageService
                            .deleteReviewImageQuietly(
                                fileName
                            );
                    }
                }
            );
    }

    // ==========================================
    // TRANSACTION VALIDATION
    // ==========================================

    private void requireActiveTransaction() {

        if (
            !TransactionSynchronizationManager
                .isActualTransactionActive()

            || !TransactionSynchronizationManager
                .isSynchronizationActive()
        ) {

            throw new IllegalStateException(
                "Aktif transaction gerekli."
            );
        }
    }
}