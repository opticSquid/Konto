package bank.konto.accountservice.utils;

import java.math.BigInteger;
import java.security.SecureRandom;

import org.springframework.stereotype.Service;

import bank.konto.accountservice.errors.DataAssertionError;

@Service
public class AccountUtil {
    private final SecureRandom seed = new SecureRandom();

    private void convertIntToIntArr(int num, int offset, int[] dest) {
        int pos = 0;
        // this will insert all numbers in reverse order
        while (num > 0) {
            dest[pos + offset] = num % 10;
            num /= 10;
            pos++;
        }
        // we need to swap the numbers in array to bring them in original order
        int finalPos = pos;
        pos = 0;
        while (pos <= finalPos) {
            dest[pos + offset] = dest[pos + offset] + dest[finalPos + offset];
            dest[finalPos + offset] = dest[pos + offset] - dest[finalPos + offset];
            dest[pos + offset] = dest[pos + offset] - dest[finalPos + offset];
            pos++;
            finalPos--;
        }
    }

    private void generateRandomAccNoDigits(int len, int offset, int dest[]) {
        dest[offset] = seed.nextInt(9) + 1; // first digit should be non zero
        for (int i = 1; i < offset + len; i++) {
            dest[i + offset] = seed.nextInt(10);
        }
    }

    private void convertAlphatoInt(String code, int offset, int[] dest) {
        for (int i = 0; i < code.length(); i++) {
            char c = code.charAt(i);
            if (c >= 'A' && c <= 'Z') {
                dest[i + offset] = c - 'A' + 1; // adding +4 in destination
            } else if (c >= '0' && c <= '9') {
                dest[i + offset] = c - '0';
            } else {
                dest[i + offset] = c;
            }
        }
    }

    private BigInteger convertBackIntArrToInt(final int[] ref) {
        final int len = ref.length;
        BigInteger res = BigInteger.valueOf(ref[len - 1]);
        BigInteger multiplier = BigInteger.ONE;
        for (int i = len - 2; i >= 0; i--) {
            multiplier = multiplier.multiply(BigInteger.valueOf(10));
            res = res.add(multiplier.add(BigInteger.valueOf(ref[i])));
        }
        return res;
    }

    public String createIBANAccountNumber(String countryCode, int branchCode) {
        if (countryCode.length() != 2) {
            throw new DataAssertionError("country code should strictly be of 2 characters",
                    new IllegalArgumentException());
        }
        if (branchCode <= 99999 && branchCode > 999999) {
            throw new DataAssertionError("branch code should strictly be of 6 characters",
                    new IllegalArgumentException());
        }
        // IBAN style account number total 22 digits:
        // <BANK_CODE_4_DIGS><BRANCH_CODE_6_DIGS>_<ACC_NUM_8_DIGS><COUNTRY_CODE_2_DIGS><CHECK_CODE_2_DIGS>
        final int[] penultimateForm = new int[22];
        // Writing "KNTO" in numeric form
        penultimateForm[0] = 11;
        penultimateForm[1] = 14;
        penultimateForm[2] = 20;
        penultimateForm[3] = 15;
        // giving 4 digit branch code
        convertIntToIntArr(branchCode, 4, penultimateForm);
        generateRandomAccNoDigits(8, 10, penultimateForm);
        convertAlphatoInt(countryCode, 18, penultimateForm);
        // Putting dummy check code initially
        penultimateForm[20] = 0;
        penultimateForm[21] = 0;
        BigInteger numericAccNo = convertBackIntArrToInt(penultimateForm);
        BigInteger checkDigit = numericAccNo.remainder(BigInteger.valueOf(97));
        checkDigit = BigInteger.valueOf(98).subtract(checkDigit);
        final BigInteger cutter = BigInteger.valueOf(10);
        if (checkDigit.intValue() < 10) {
            penultimateForm[21] = checkDigit.intValue();
        } else {
            penultimateForm[21] = checkDigit.remainder(cutter).intValue();
            checkDigit = checkDigit.divide(cutter);
            penultimateForm[20] = checkDigit.remainder(cutter).intValue();
        }
        // starts with country code
        StringBuilder sb = new StringBuilder(countryCode);
        // adds check digits
        sb.append(penultimateForm[20]);
        sb.append(penultimateForm[21]);
        // adds bank name
        sb.append("KNTO");
        // adds branch code
        sb.append(branchCode);
        // adds account number
        for (int i = 10; i < 18; i++) {
            sb.append(penultimateForm[i]);
        }
        return sb.toString();
    }

}
