package com.jpmc.midascore.component;

import com.jpmc.midascore.entity.TransactionRecord;
import com.jpmc.midascore.entity.UserRecord;
import com.jpmc.midascore.foundation.Incentive;
import com.jpmc.midascore.foundation.Transaction;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class TransactionProcessor {

    private static final Logger logger = LoggerFactory.getLogger(TransactionProcessor.class);

    private final DatabaseConduit databaseConduit;
    private final IncentiveClient incentiveClient;

    public TransactionProcessor(DatabaseConduit databaseConduit, IncentiveClient incentiveClient) {
        this.databaseConduit = databaseConduit;
        this.incentiveClient = incentiveClient;
    }

    public void process(Transaction transaction) {
        UserRecord sender = databaseConduit.findUserById(transaction.getSenderId());
        UserRecord recipient = databaseConduit.findUserById(transaction.getRecipientId());

        if (!isValid(sender, recipient, transaction)) {
            logger.info("Discarding invalid transaction: {}", transaction);
            return;
        }

        Incentive incentive = incentiveClient.getIncentive(transaction);
        float incentiveAmount = incentive != null ? incentive.getAmount() : 0f;

        sender.setBalance(sender.getBalance() - transaction.getAmount());
        recipient.setBalance(recipient.getBalance() + transaction.getAmount() + incentiveAmount);

        databaseConduit.save(sender);
        databaseConduit.save(recipient);
        databaseConduit.save(new TransactionRecord(sender, recipient, transaction.getAmount(), incentiveAmount));

        logger.info("Processed transaction: {} with incentive: {}", transaction, incentiveAmount);
    }

    private boolean isValid(UserRecord sender, UserRecord recipient, Transaction transaction) {
        if (sender == null || recipient == null) {
            return false;
        }
        return sender.getBalance() >= transaction.getAmount();
    }
}
