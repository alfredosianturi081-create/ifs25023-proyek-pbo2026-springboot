package org.delcom.ifs25023springbootagristock;

import java.util.UUID;

public final class TestSecrets {

    private TestSecrets() {
    }

    public static String random() {
        return UUID.randomUUID().toString();
    }
}
