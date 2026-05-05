package hack.skate.client.core.guard.impl;

import java.net.InetAddress;
import java.net.UnknownHostException;
import hack.skate.client.core.guard.CheckResult;
import hack.skate.client.core.guard.RuntimeCheck;

public class NetworkCheck
implements RuntimeCheck {
    @Override
    public CheckResult check() {
        try {
            InetAddress address = InetAddress.getByName("www.google.com");
            return address.isReachable(1000) ? CheckResult.SUCCESS : CheckResult.FAIL;
        }
        catch (UnknownHostException e) {
            return CheckResult.FAIL;
        }
        catch (Exception e) {
            System.exit(1002);
            return CheckResult.FAIL;
        }
    }
}
