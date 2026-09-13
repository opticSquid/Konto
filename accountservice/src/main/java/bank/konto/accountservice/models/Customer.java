package bank.konto.accountservice.models;

import java.math.BigInteger;
import java.util.Optional;

import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

import bank.konto.accountservice.models.enums.EmploymentStatus;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@Table(name = "individual_customer_details", schema = "accounts")
public class Customer {
    @Id
    private BigInteger customerId;
    private String firstName;
    private String lastName;
    private Optional<String> middleName;
    private Integer countryCode;
    private String phoneNumber;
    private Optional<String> email;
    private EmploymentStatus employmentStatus;
    private Optional<String> flatNo;
    private String buildingNo;
    private String region;
    private String province;
    private String municipality;
    private String country;
    private Integer postalcode;
    private String nationalIdLoc;
    private String proofOfAddressLoc;

}
