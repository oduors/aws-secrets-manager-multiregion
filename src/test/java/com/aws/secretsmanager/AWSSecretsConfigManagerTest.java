package com.aws.secretsmanager;

import com.aws.secretsmanager.config.AWSSecretsConfigManager;
import org.junit.Test;
import static org.junit.Assert.*;

public class AWSSecretsConfigManagerTest {

    @Test
    public void testGetInstance() {
        AWSSecretsConfigManager instance1 = AWSSecretsConfigManager.getInstance();
        AWSSecretsConfigManager instance2 = AWSSecretsConfigManager.getInstance();
        assertNotNull(instance1);
        assertNotNull(instance2);
        assertSame(instance1, instance2);
    }

    // Add more tests as needed
}
