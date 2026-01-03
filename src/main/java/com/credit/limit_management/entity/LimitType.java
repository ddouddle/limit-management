package com.credit.limit_management.entity;

/**
 * Enum representing different types of limits in the system.
 * Each user can have one limit account per limit type.
 */
public enum LimitType {
    
    /**
     * Credit Limit
     * The maximum amount a user can borrow or spend on credit.
     * Commonly used for credit cards or credit lines.
     * Example: A user has a $10,000 credit limit for purchases.
     */
    CREDIT,
    
    /**
     * Loan Limit
     * The maximum amount a user can borrow as a loan.
     * Used for personal loans, business loans, etc.
     * Example: A user is eligible to apply for loans up to $50,000.
     */
    LOAN,
    
    /**
     * Withdrawal Limit
     * The maximum amount a user can withdraw from their account.
     * Used for ATM withdrawals or cash withdrawals.
     * Example: Daily withdrawal limit of $500 from ATM.
     */
    WITHDRAWAL,
    
    /**
     * Transfer Limit
     * The maximum amount a user can transfer to other accounts.
     * Used for bank transfers, peer-to-peer payments, etc.
     * Example: Daily transfer limit of $20,000 to external accounts.
     */
    TRANSFER
}
