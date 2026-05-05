package hack.skate.client.core.guard;

import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import hack.skate.client.core.ConnectionManager;
import hack.skate.client.core.guard.impl.EnvironmentCheck;
import hack.skate.client.core.guard.impl.NetworkCheck;
import hack.skate.client.core.guard.impl.SandboxCheck;

public class RuntimeGuard {
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
    private Thread checkThread;
    public static boolean e = false;
    private List<RuntimeCheck> checks = List.of(new EnvironmentCheck(), new NetworkCheck(), new SandboxCheck());

    public void blockPrint() {
    }

    public void unblockPrint() {
    }

    public void startChecks() {
        this.scheduler.scheduleAtFixedRate(() -> {
            for (RuntimeCheck check : this.checks) {
                try {
                    check.check();
                }
                catch (Exception exception) {}
            }
        }, 0L, 10L, TimeUnit.SECONDS);
    }

    public void stopChecks() {
        if (this.checkThread != null && this.checkThread.isAlive()) {
            this.checkThread.interrupt();
        }
        this.scheduler.shutdown();
        this.unblockPrint();
    }

    public void onJoinWorld() {
        for (RuntimeCheck check : this.checks) {
            try {
                check.check();
            }
            catch (Exception exception) {}
        }
        ConnectionManager.instance.sendKeepAlive();
    }
}
