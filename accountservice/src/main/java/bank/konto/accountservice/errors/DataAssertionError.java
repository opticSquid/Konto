package bank.konto.accountservice.errors;

public class DataAssertionError extends RuntimeException {

    public DataAssertionError(String message, Throwable cause) {
        super(message, cause);
    }
}
