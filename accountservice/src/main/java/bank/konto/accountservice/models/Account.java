package bank.konto.accountservice.models;

import java.math.BigInteger;

import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@Table(name = "accounts", schema = "individual_customers")
public class Account {
    @Id
    private String accountId;
    private BigInteger customerId;
    private String branchCode;

}
