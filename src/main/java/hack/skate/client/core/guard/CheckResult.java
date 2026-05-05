package hack.skate.client.core.guard;

public class CheckResult {
    public static final CheckResult SUCCESS = new CheckResult("Success");
    public static final CheckResult FAIL = new CheckResult("Fail");
    private String status;

    private CheckResult(String status) {
        this.status = status;
    }

    public String getStatus() {
        return this.status;
    }
}
