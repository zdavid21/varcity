package hack.skate.client.core.guard.impl;

import java.lang.management.ManagementFactory;
import java.lang.management.RuntimeMXBean;
import hack.skate.client.core.guard.CheckResult;
import hack.skate.client.core.guard.RuntimeCheck;

public class IntegrityCheck
implements RuntimeCheck {
    private static final String[] naughtyFlags = new String[]{"-XBootclasspath", "-javaagent", "-Xdebug", "-agentlib", "-Xrunjdwp", "-Xnoagent", "-verbose", "-DproxySet", "-DproxyHost", "-DproxyPort", "-Djavax.net.ssl.trustStore", "-Djavax.net.ssl.trustStorePassword"};

    @Override
    public CheckResult check() {
        try {
            RuntimeMXBean runtimeBean = ManagementFactory.getRuntimeMXBean();
            String jvmArgs = runtimeBean.getInputArguments().toString();
            for (String arg : naughtyFlags) {
                if (!jvmArgs.contains(arg)) continue;
                return CheckResult.FAIL;
            }
            if (IntegrityCheck.isClassLoaded("sun.instrument.InstrumentationImpl") || IntegrityCheck.isClassLoaded("java.lang.instrument.Instrumentation") || IntegrityCheck.isClassLoaded("java.lang.instrument.ClassFileTransformer")) {
                return CheckResult.FAIL;
            }
            return CheckResult.SUCCESS;
        }
        catch (Throwable e) {
            return CheckResult.FAIL;
        }
    }

    private static boolean isClassLoaded(String clazz) {
        try {
            Class<?> loadedClass = Class.forName(clazz, false, Thread.currentThread().getContextClassLoader());
            return loadedClass != null;
        }
        catch (ClassNotFoundException e) {
            return false;
        }
    }
}
