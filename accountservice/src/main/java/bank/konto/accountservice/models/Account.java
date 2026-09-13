package bank.konto.accountservice.models;

import java.math.BigInteger;

import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@Table(name = "account_details", schema = "accounts")
public class Account {
    @Id
    private String accountNumber;
    private BigInteger customerId;
    private BigInteger opsId;

}
