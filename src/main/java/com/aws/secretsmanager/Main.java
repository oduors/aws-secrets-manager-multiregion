package com.aws.secretsmanager;

import com.aws.secretsmanager.config.AWSSecretsConfigManager;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.Map;

public class Main {
    private static final Logger logger = LogManager.getLogger(Main.class);

    public static void main(String[] args) {
        logger.info("Starting AWS Secrets Manager Multi-Region retrieval");

        AWSSecretsConfigManager manager = AWSSecretsConfigManager.getInstance();
        Map<String, String> secrets = manager.getSecrets("Application", "APPLICATION_TAG_FOR_AWS");

        logger.info("Retrieved {} secrets in total", secrets.size());
        for (String secretName : secrets.keySet()) {
            logger.info("Secret Name: {}", secretName);
        }

        logger.info("AWS Secrets Manager Multi-Region retrieval completed");
    }
}
